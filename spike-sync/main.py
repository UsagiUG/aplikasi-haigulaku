"""HaiGulaKu - spike sinkronisasi (salinan spike-server + endpoint sinkronisasi).

Endpoint:
  GET  /health           -> cek server hidup
  GET  /                 -> halaman uji: login Google, kirim entri contoh, cek perubahan, pulihkan
  POST /auth/google      -> body {"id_token": "..."}; balas sub + email jika token sah
  POST /sync/entri       -> kirim entri baru, berubah, atau dihapus (wajib login)
  PUT  /sync/pengaturan  -> kirim batas harian (wajib login)
  GET  /sync/perubahan   -> cek berkala (K-20): perubahan sejak penanda, per halaman (wajib login)
  GET  /sync/pulihkan    -> sementara dipertahankan: sama dengan /sync/perubahan dari 0 sampai habis

Endpoint /sync/* wajib header: Authorization: Bearer <ID token Google>.
Akun ditentukan oleh `sub` di dalam token, bukan oleh data yang dikirim aplikasi.
"""
import html
import logging
import os
import re
from datetime import datetime, timezone
from functools import lru_cache
from typing import Callable

import cachecontrol
import requests
from fastapi import Depends, FastAPI, HTTPException, Query
from fastapi.responses import HTMLResponse, JSONResponse
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token
from pydantic import BaseModel, Field

from db import PenandaTidakDikenal, PenyimpananSQLite
from model import KirimEntriIn, PengaturanIn

GOOGLE_CLIENT_ID = os.environ.get("GOOGLE_CLIENT_ID", "").strip()
LOKASI_DB = os.environ.get("SYNC_DB_PATH", "sync.db")

log = logging.getLogger("uvicorn.error")
app = FastAPI(title="HaiGulaKu spike sinkronisasi", docs_url=None, redoc_url=None)

# google-auth sendiri tidak menyimpan kunci publik Google, jadi tanpa ini setiap permintaan
# /sync mengunduh ulang kunci itu. CacheControl menyimpannya selama yang diizinkan header
# Cache-Control dari Google (cara yang disarankan dokumentasi google-auth).
_google_request = google_requests.Request(session=cachecontrol.CacheControl(requests.Session()))


# ---------- Verifikasi login Google (sama seperti spike-server) ----------
def verifikasi_token_google(token: str) -> dict:
    """Cek tanda tangan, masa berlaku, issuer, audience == Client ID, dan email terverifikasi."""
    if not GOOGLE_CLIENT_ID:
        raise HTTPException(503, "GOOGLE_CLIENT_ID belum diset di server")
    try:
        claims = id_token.verify_oauth2_token(
            token, _google_request, GOOGLE_CLIENT_ID, clock_skew_in_seconds=10
        )
    except ValueError as e:
        # Jangan pernah log token-nya, cukup alasannya.
        log.info("token ditolak: %s", e)
        raise HTTPException(401, "ID token tidak sah")
    if not claims.get("email_verified"):
        raise HTTPException(401, "Email Google belum terverifikasi")
    return claims


def ambil_pemverifikasi() -> Callable[[str], dict]:
    """Dependency. Di test diganti versi palsu lewat app.dependency_overrides."""
    return verifikasi_token_google


_bearer = HTTPBearer(auto_error=False)


def akun_saat_ini(
    kredensial: HTTPAuthorizationCredentials | None = Depends(_bearer),
    verifikasi: Callable[[str], dict] = Depends(ambil_pemverifikasi),
) -> str:
    """Kembalikan `sub` akun yang sedang login. Tanpa token sah: 401."""
    if kredensial is None or kredensial.scheme.lower() != "bearer":
        raise HTTPException(401, "Wajib login", headers={"WWW-Authenticate": "Bearer"})
    token = kredensial.credentials
    if not 20 <= len(token) <= 4096:
        raise HTTPException(401, "ID token tidak sah", headers={"WWW-Authenticate": "Bearer"})
    return verifikasi(token)["sub"]


@lru_cache
def _penyimpanan_bawaan() -> PenyimpananSQLite:
    return PenyimpananSQLite(LOKASI_DB)


def ambil_penyimpanan() -> PenyimpananSQLite:
    """Dependency. Di test diganti database sementara."""
    return _penyimpanan_bawaan()


def jam_server() -> datetime:
    """Dependency: jam server saat kiriman diterima, untuk koreksi waktu (K-23).
    Di test diganti jam tetap."""
    return datetime.now(timezone.utc)


# ---------- Endpoint lama dari spike-server ----------
class TokenIn(BaseModel):
    # ID token Google biasanya ~1-2 KB; batasi agar input aneh ditolak.
    id_token: str = Field(min_length=20, max_length=4096)


@app.get("/health")
def health():
    return {"status": "ok", "client_id_set": bool(GOOGLE_CLIENT_ID)}


@app.post("/auth/google")
def auth_google(body: TokenIn, verifikasi: Callable[[str], dict] = Depends(ambil_pemverifikasi)):
    claims = verifikasi(body.id_token)
    return {"sub": claims["sub"], "email": claims.get("email"), "name": claims.get("name")}


# ---------- Endpoint sinkronisasi ----------
@app.post("/sync/entri")
def sync_entri(
    body: KirimEntriIn,
    sub: str = Depends(akun_saat_ini),
    db: PenyimpananSQLite = Depends(ambil_penyimpanan),
    sekarang: datetime = Depends(jam_server),
):
    hasil = db.simpan_entri(sub, body.entri, sekarang)
    log.info("sync/entri: %d diterima", len(hasil["diterima"]))
    return hasil


@app.put("/sync/pengaturan")
def sync_pengaturan(
    body: PengaturanIn,
    sub: str = Depends(akun_saat_ini),
    db: PenyimpananSQLite = Depends(ambil_penyimpanan),
    sekarang: datetime = Depends(jam_server),
):
    return db.simpan_pengaturan(sub, body, sekarang)


@app.get("/sync/perubahan")
def sync_perubahan(
    sejak: str = Query(default="", max_length=20),
    batas: int = Query(default=200, ge=1, le=500),
    sub: str = Depends(akun_saat_ini),
    db: PenyimpananSQLite = Depends(ambil_penyimpanan),
):
    """Cek berkala (K-20). `sejak` kosong atau 0 = dari awal (pemulihan setelah login)."""
    if sejak == "":
        sejak = "0"
    if not re.fullmatch(r"[0-9]+", sejak):
        raise HTTPException(422, "sejak harus bilangan bulat >= 0")
    try:
        return db.baca_perubahan_sejak(sub, int(sejak), batas)
    except PenandaTidakDikenal:
        return JSONResponse(status_code=409, content={"kode": "penanda_tidak_dikenal"})


@app.get("/sync/pulihkan")
def sync_pulihkan(
    sub: str = Depends(akun_saat_ini),
    db: PenyimpananSQLite = Depends(ambil_penyimpanan),
):
    return db.pulihkan(sub)


# ---------- Halaman uji ----------
PAGE = """<!doctype html>
<html lang="id"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>HaiGulaKu spike sinkronisasi</title>
<script src="https://accounts.google.com/gsi/client" async></script>
<style>body{font-family:sans-serif;margin:24px;max-width:640px}pre{background:#eee;padding:12px;white-space:pre-wrap;word-break:break-all}
button{padding:8px 12px;margin:4px 4px 4px 0}</style>
</head><body>
<h2>Uji sinkronisasi HaiGulaKu</h2>
<div id="g_id_onload" data-client_id="__CID__" data-callback="onCred" data-auto_prompt="false"></div>
<div class="g_id_signin" data-type="standard"></div>
<p>
  <button onclick="kirimContoh()">Kirim 1 entri contoh</button>
  <button onclick="hapusTerakhir()">Hapus entri terakhir</button>
  <button onclick="aturBatas()">Atur batas 130 g</button>
  <button onclick="cekPerubahan()">Cek perubahan</button>
  <button onclick="pulihkan()">Pulihkan (dari awal)</button>
</p>
<p>Hasil dari server:</p><pre id="out">(belum login)</pre>
<script>
let idToken = null, terakhir = null, penanda = '0';
// Zona waktu browser, mis. "+07:00" (K-23).
const zona = (() => { const m = -new Date().getTimezoneOffset(), a = Math.abs(m);
  return (m < 0 ? '-' : '+') + String(Math.floor(a / 60)).padStart(2, '0') + ':' + String(a % 60).padStart(2, '0'); })();
const out = document.getElementById('out');
const tampil = async (r) => { out.textContent = 'HTTP ' + r.status + '\\n' + JSON.stringify(await r.json(), null, 2); };
const kirim = (method, url, body) => {
  if (!idToken) { out.textContent = 'Login dulu.'; return null; }
  return fetch(url, {method, headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer ' + idToken},
    body: body ? JSON.stringify(body) : undefined});
};
async function onCred(resp) {
  idToken = resp.credential;   // token hanya disimpan di memori halaman, tidak ditampilkan
  out.textContent = 'mengirim token ke server...';
  await tampil(await fetch('/auth/google', {method: 'POST', headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({id_token: idToken})}));
}
async function kirimContoh() {
  const sekarang = new Date().toISOString();
  terakhir = {id: crypto.randomUUID(), tanggal: sekarang.slice(0, 10), nama_makanan: 'Nasi putih (contoh)',
    karbohidrat_g: 40, sumber: 'manual', diubah_pada: sekarang, dihapus_pada: null, zona_waktu: zona};
  const r = kirim('POST', '/sync/entri', {entri: [{...terakhir, dikirim_pada: new Date().toISOString()}]});
  if (r) await tampil(await r);
}
async function hapusTerakhir() {
  if (!terakhir) { out.textContent = 'Kirim entri contoh dulu.'; return; }
  const sekarang = new Date().toISOString();
  const r = kirim('POST', '/sync/entri', {entri: [{...terakhir, diubah_pada: sekarang, dihapus_pada: sekarang,
    dikirim_pada: new Date().toISOString()}]});
  if (r) await tampil(await r);
}
async function aturBatas() {
  const r = kirim('PUT', '/sync/pengaturan', {jenis_batas: 'kustom', nilai_batas_g: 130, diubah_pada: new Date().toISOString(),
    dikirim_pada: new Date().toISOString()});
  if (r) await tampil(await r);
}
async function cekPerubahan() {
  const r = kirim('GET', '/sync/perubahan?sejak=' + encodeURIComponent(penanda)); if (!r) return;
  const res = await r; const data = await res.json();
  if (res.ok) penanda = data.penanda;   // disimpan apa adanya, tidak dihitung (K-20)
  out.textContent = 'HTTP ' + res.status + '\\n' + JSON.stringify(data, null, 2);
}
async function pulihkan() { penanda = '0'; await cekPerubahan(); }
</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def index():
    if not GOOGLE_CLIENT_ID:
        return HTMLResponse("<p>Server hidup. GOOGLE_CLIENT_ID belum diset.</p>")
    return HTMLResponse(PAGE.replace("__CID__", html.escape(GOOGLE_CLIENT_ID)))
