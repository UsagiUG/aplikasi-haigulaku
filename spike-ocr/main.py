"""HaiGulaKu v2 - spike server: verifikasi Google ID token.

Endpoint:
  GET  /health       -> cek server hidup
  GET  /             -> halaman uji "Sign in with Google" (buka dari HP)
  POST /auth/google  -> body {"id_token": "..."}; balas sub + email jika token sah
  GET  /ocr          -> halaman uji foto label gizi (buka dari HP)
  POST /ocr          -> body = byte gambar (JPEG/PNG/HEIC); balas teks OCR + angka gizi (wajib login)
  POST /sampel       -> simpan foto + laporan + angka benar ke Blob Storage (butuh passcode)

POST /ocr wajib header: Authorization: Bearer <ID token Google>, karena spec bagian 2:
fitur OCR hanya dapat dipakai oleh pengguna yang sudah login.
"""
import base64
import hmac
import html
import io
import json
import logging
import re
import uuid
from datetime import datetime, timezone
import os
import time
from typing import Callable

import cachecontrol
import requests
from fastapi import Depends, FastAPI, HTTPException, Request
from fastapi.concurrency import run_in_threadpool
from fastapi.responses import HTMLResponse
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token
from PIL import Image, ImageOps
from pillow_heif import register_heif_opener
from pydantic import BaseModel, Field

import ocr_parse

GOOGLE_CLIENT_ID = os.environ.get("GOOGLE_CLIENT_ID", "").strip()
AZURE_VISION_ENDPOINT = os.environ.get("AZURE_VISION_ENDPOINT", "").strip().rstrip("/")
AZURE_VISION_KEY = os.environ.get("AZURE_VISION_KEY", "").strip()
MAX_GAMBAR = 6 * 1024 * 1024  # 6 MB; halaman uji sudah memperkecil foto ke ~1 MB
# Pengumpulan sampel uji (opsional). Tanpa dua env ini, /sampel menjawab 503.
SAMPEL_CONN = os.environ.get("SAMPEL_CONN", "").strip()   # connection string storage account
SAMPEL_PASSCODE = os.environ.get("SAMPEL_PASSCODE", "").strip()   # passcode yang dibagikan ke tim
SAMPEL_CONTAINER = "sampel"

log = logging.getLogger("uvicorn.error")
register_heif_opener()  # supaya Pillow bisa membuka HEIC/HEIF (format default kamera sebagian HP)
HEIC_BRANDS = {b"heic", b"heix", b"hevc", b"hevx", b"heim", b"heis", b"mif1", b"msf1"}


def _is_heic(b: bytes) -> bool:
    return b[4:8] == b"ftyp" and b[8:12] in HEIC_BRANDS


def _heic_ke_jpeg(b: bytes) -> bytes:
    """HEIC -> JPEG (sisi terpanjang 2000 px), karena Azure Vision tidak menerima HEIC."""
    img = ImageOps.exif_transpose(Image.open(io.BytesIO(b))).convert("RGB")
    img.thumbnail((2000, 2000))
    out = io.BytesIO()
    img.save(out, "JPEG", quality=90)
    return out.getvalue()

# Versi server = hash commit git terakhir yang mengubah kode server (main.py, ocr_parse.py,
# requirements.txt, Dockerfile). Diisi saat build: docker build --build-arg VERSI=<hash>.
# Sama dengan tag image, jadi /health menunjukkan commit mana yang sedang jalan di Azure.
# "dev" berarti server dijalankan tanpa versi (mis. langsung di laptop).
VERSI = os.environ.get("VERSI", "").strip() or "dev"
app = FastAPI(title="HaiGulaKu spike", docs_url=None, redoc_url=None)
# google-auth sendiri tidak menyimpan kunci publik Google, jadi tanpa ini setiap permintaan
# mengunduh ulang kunci itu. CacheControl menyimpannya selama yang diizinkan header
# Cache-Control dari Google (cara yang disarankan dokumentasi google-auth).
_google_request = google_requests.Request(session=cachecontrol.CacheControl(requests.Session()))


# ---------- Verifikasi login Google (disalin dari spike-sync) ----------
# Salinan kode ini (verifikasi_token_google, ambil_pemverifikasi, akun_saat_ini) ada di
# spike-sync/main.py, branch spike-sync. Ubah keduanya dalam satu commit (K-24).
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


class TokenIn(BaseModel):
    # ID token Google biasanya ~1-2 KB; batasi agar input aneh ditolak.
    id_token: str = Field(min_length=20, max_length=4096)


@app.get("/health")
def health():
    return {"status": "ok", "versi": VERSI, "client_id_set": bool(GOOGLE_CLIENT_ID),
            "ocr_set": bool(AZURE_VISION_ENDPOINT and AZURE_VISION_KEY),
            "sampel_set": bool(SAMPEL_CONN and SAMPEL_PASSCODE)}


@app.post("/auth/google")
def auth_google(body: TokenIn, verifikasi: Callable[[str], dict] = Depends(ambil_pemverifikasi)):
    claims = verifikasi(body.id_token)
    return {"sub": claims["sub"], "email": claims.get("email"), "name": claims.get("name")}


PAGE = """<!doctype html>
<html lang="id"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>HaiGulaKu spike</title>
<script src="https://accounts.google.com/gsi/client" async></script>
<style>body{font-family:sans-serif;margin:24px;max-width:600px}pre{background:#eee;padding:12px;white-space:pre-wrap;word-break:break-all}</style>
</head><body>
<h2>Uji login Google ke server</h2>
<div id="g_id_onload" data-client_id="__CID__" data-callback="onCred" data-auto_prompt="false"></div>
<div class="g_id_signin" data-type="standard"></div>
<p>Hasil dari server:</p><pre id="out">(belum login)</pre>
<script>
async function onCred(resp) {
  const out = document.getElementById('out');
  out.textContent = 'mengirim token ke server...';
  const r = await fetch('/auth/google', {method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({id_token: resp.credential})});
  out.textContent = 'HTTP ' + r.status + '\\n' + JSON.stringify(await r.json(), null, 2);
}
</script>
</body></html>"""


@app.get("/", response_class=HTMLResponse)
def index():
    if not GOOGLE_CLIENT_ID:
        return HTMLResponse("<p>Server hidup. GOOGLE_CLIENT_ID belum diset.</p>")
    return HTMLResponse(PAGE.replace("__CID__", html.escape(GOOGLE_CLIENT_ID)))


# ---------------------------------------------------------------- OCR (spike)

def _azure_read(gambar: bytes):
    """Kirim gambar ke Azure AI Vision Read API v3.2 (tersedia di semua region, termasuk India).

    Read v3.2 bersifat asinkron: kirim gambar, lalu tanya hasilnya berkala sampai selesai.
    Balas daftar baris {"text", "box": [x1, y1, x2, y2]}.
    """
    kunci = {"Ocp-Apim-Subscription-Key": AZURE_VISION_KEY}
    r = requests.post(f"{AZURE_VISION_ENDPOINT}/vision/v3.2/read/analyze",
                      headers={**kunci, "Content-Type": "application/octet-stream"},
                      data=gambar, timeout=30)
    if r.status_code != 202:
        # Isi error Azure tidak memuat kunci; aman dicatat.
        log.info("Azure Vision %s: %s", r.status_code, r.text[:300])
        raise HTTPException(502, f"Azure Vision menolak ({r.status_code}): {r.text[:200]}")
    hasil_url = r.headers["Operation-Location"]
    batas = time.monotonic() + 30
    while True:
        time.sleep(0.5)
        h = requests.get(hasil_url, headers=kunci, timeout=30)
        if h.status_code != 200:
            raise HTTPException(502, f"Azure Vision gagal ({h.status_code}): {h.text[:200]}")
        j = h.json()
        if j.get("status") == "succeeded":
            break
        if j.get("status") == "failed" or time.monotonic() > batas:
            raise HTTPException(502, "Azure Vision gagal membaca gambar")
    lines = []
    for hal in j.get("analyzeResult", {}).get("readResults", []):
        for ln in hal.get("lines", []):
            b = ln["boundingBox"]  # 8 angka: x1,y1,x2,y2,x3,y3,x4,y4
            xs, ys = b[0::2], b[1::2]
            lines.append({"text": ln["text"], "box": [min(xs), min(ys), max(xs), max(ys)]})
    return lines


@app.post("/ocr")
async def ocr(request: Request, sub: str = Depends(akun_saat_ini)):
    # Token dicek sebelum gambar dibaca, jadi tanpa login tidak ada kuota Azure yang terpakai.
    if not (AZURE_VISION_ENDPOINT and AZURE_VISION_KEY):
        raise HTTPException(503, "AZURE_VISION_ENDPOINT / AZURE_VISION_KEY belum diset di server")
    if int(request.headers.get("content-length") or 0) > MAX_GAMBAR:
        raise HTTPException(413, "Gambar terlalu besar (maks 6 MB)")
    gambar = await request.body()
    if len(gambar) > MAX_GAMBAR:
        raise HTTPException(413, "Gambar terlalu besar (maks 6 MB)")
    if _is_heic(gambar):
        try:
            gambar = await run_in_threadpool(_heic_ke_jpeg, gambar)
        except Exception as e:
            raise HTTPException(415, f"Foto HEIC tidak bisa dibuka: {e}")
    # Cek tanda tangan file: hanya JPEG atau PNG (HEIC sudah diubah ke JPEG di atas).
    if not (gambar[:3] == b"\xff\xd8\xff" or gambar[:8] == b"\x89PNG\r\n\x1a\n"):
        raise HTTPException(415, "Hanya gambar JPEG, PNG, atau HEIC")
    t0 = time.monotonic()
    # Jalankan di thread lain supaya server tidak macet saat menunggu Azure.
    lines = await run_in_threadpool(_azure_read, gambar)  # gambar tidak disimpan di mana pun
    ms = int((time.monotonic() - t0) * 1000)
    return {"gizi": ocr_parse.parse(lines), "durasi_ocr_ms": ms,
            "baris": [l["text"] for l in lines],
            # posisi tiap baris, supaya kasus gagal bisa dijadikan tes persis apa adanya
            "baris_detail": lines}


OCR_PAGE = """<!doctype html>
<html lang="id"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Uji OCR label gizi</title>
<style>body{font-family:sans-serif;margin:16px;max-width:640px}pre{background:#eee;padding:10px;white-space:pre-wrap;word-break:break-word;font-size:13px}
table{border-collapse:collapse}td{border:1px solid #bbb;padding:4px 8px}label.b{display:inline-block;padding:14px 18px;background:#1a73e8;color:#fff;border-radius:8px;font-size:18px}
img{max-width:100%;margin-top:8px}[hidden]{display:none!important}
.kotak{border:1px solid #bbb;border-radius:8px;padding:10px;margin:10px 0}.ket{font-size:14px;color:#555}
label.isi{display:block;margin-top:10px;font-size:15px}
label.isi input{display:block;box-sizing:border-box;width:100%;max-width:320px;margin-top:3px;padding:8px;font-size:16px}
.baris{display:flex;gap:6px;max-width:320px}.baris input{flex:1;min-width:0}.baris select{margin-top:3px;padding:8px;font-size:16px}</style></head><body>
<h2>Uji OCR label gizi</h2>
<p style="color:#666;font-size:13px">versi server: __VERSI__</p>
<div class="kotak"><b>Login Google</b> <span class="ket">(OCR hanya untuk pengguna yang sudah login)</span>
<div id="g_id_onload" data-client_id="__CID__" data-callback="onCred" data-auto_prompt="false"></div>
<div class="g_id_signin" data-type="standard" style="margin-top:6px"></div>
<p id="lg" class="ket">Belum login.</p></div>
<p>Foto tabel <b>Informasi Nilai Gizi</b> dari dekat, lurus, dan terang. Foto hanya disimpan kalau kamu menekan <b>Kirim sebagai sampel</b> (untuk uji tim, dihapus setelah uji selesai).</p>
<label class="b" id="ambil" hidden>Ambil / pilih foto<input id="f" type="file" accept="image/*" hidden></label>
<p id="st"></p>
<p id="fi" style="color:#666;font-size:14px"></p>
<table id="tb"></table>
<p><button id="salin" hidden style="padding:10px 14px;font-size:16px">Salin laporan</button> <span id="info"></span></p>
<div id="smp" hidden class="kotak">
<b>Kirim sebagai sampel</b> (opsional)<br><span class="ket">Isi sesuai yang tertulis di label (per sajian),
bukan menyalin hasil di atas. Foto + laporan disimpan untuk uji tim.</span>
<label class="isi">Nama produk *<input id="bp" maxlength="60" placeholder="mis. Roma Kelapa Cream"></label>
<label class="isi">Karbohidrat total (g) *<input id="bk" inputmode="decimal"></label>
<label class="isi">Takaran saji<span class="baris"><input id="bt" inputmode="decimal">
<select id="btsat"><option value="g">g</option><option value="ml">ml</option></select></span></label>
<label class="isi">Sajian per kemasan<input id="bs" inputmode="decimal"></label>
<label class="isi">Inisial pengirim (opsional)<input id="ini" maxlength="10"></label>
<label class="isi">Passcode *<input id="kode" autocomplete="off"></label>
<button id="kirim" style="padding:10px 14px;font-size:16px;margin-top:6px">Kirim sebagai sampel</button>
<p id="hs"></p>
</div>
<details><summary>Teks mentah dari OCR</summary><pre id="raw"></pre></details>
<img id="pv">
<script>
const $ = id => document.getElementById(id);
window.addEventListener('unhandledrejection', e => { $('st').textContent = 'Error tak terduga: ' + e.reason; });
async function kecilkan(file) {            // perkecil ke sisi terpanjang 2000 px, JPEG
  const img = await createImageBitmap(file);
  const s = Math.min(1, 2000 / Math.max(img.width, img.height));
  const c = document.createElement('canvas');
  c.width = Math.round(img.width * s); c.height = Math.round(img.height * s);
  c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
  return new Promise(r => c.toBlob(r, 'image/jpeg', 0.9));
}
function isi(g) {
  const nama = {takaran_saji:'Takaran saji', karbohidrat_total:'Karbohidrat total', sajian_per_kemasan:'Sajian per kemasan'};
  let h = '';
  for (const k in nama) {
    const v = g[k];
    const t = v ? ((v.kurang_dari ? '&lt; ' : '') + v.nilai + ' ' + (v.satuan || '')) : '<b style=color:#c00>tidak terbaca</b>';
    h += '<tr><td>' + nama[k] + '</td><td>' + t + '</td></tr>';
  }
  $('tb').innerHTML = h;
}
let salinan = '', fotoTerakhir = null, msTerakhir = null;
let tokenGoogle = '';  // ID token hanya disimpan di memori halaman, tidak di localStorage
function isiToken(t) {  // bagian tengah token (payload) berisi email; hanya untuk ditampilkan
  const b = t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(b), c => c.charCodeAt(0))));
}
function onCred(resp) {
  tokenGoogle = resp.credential;
  let email = '';
  try { email = isiToken(tokenGoogle).email || ''; } catch (e) {}
  $('lg').textContent = 'Login sebagai ' + email + '. Kalau nanti muncul "sesi login habis", tekan tombol login lagi.';
  $('ambil').hidden = false;
}
function simpanLokal(k, v) { try { localStorage.setItem(k, v); } catch (e) {} }
function ambilLokal(k) { try { return localStorage.getItem(k) || ''; } catch (e) { return ''; } }
$('kode').value = ambilLokal('passcode'); $('ini').value = ambilLokal('inisial');
function keBase64(blob) {
  return new Promise((ok, gagal) => { const r = new FileReader();
    r.onload = () => ok(String(r.result).split(',')[1]); r.onerror = () => gagal(r.error); r.readAsDataURL(blob); });
}
$('kirim').onclick = async () => {
  if (!fotoTerakhir) return;
  if (!$('bp').value.trim()) { $('hs').textContent = 'Isi nama produk dulu.'; return; }
  if (!$('bk').value.trim()) { $('hs').textContent = 'Isi karbohidrat yang benar dulu.'; return; }
  simpanLokal('passcode', $('kode').value.trim()); simpanLokal('inisial', $('ini').value.trim());
  $('kirim').disabled = true; $('hs').textContent = 'mengirim...';
  try {
    const body = JSON.stringify({passcode: $('kode').value.trim(), produk: $('bp').value.trim(), inisial: $('ini').value.trim(), ms_hp: msTerakhir,
      laporan: salinan, foto_b64: await keBase64(fotoTerakhir),
      benar: {karbohidrat_total: $('bk').value.trim(), takaran_saji: $('bt').value.trim(), takaran_saji_satuan: $('btsat').value, sajian_per_kemasan: $('bs').value.trim()}});
    const r = await fetch('/sampel', {method: 'POST', headers: {'Content-Type': 'application/json'}, body});
    const teks = await r.text();
    let j; try { j = JSON.parse(teks); } catch (e) { j = {detail: teks.slice(0, 300)}; }
    if (!r.ok) { $('hs').textContent = 'Gagal (HTTP ' + r.status + '): ' + (j.detail || ''); $('kirim').disabled = false; return; }
    $('hs').textContent = 'Terkirim. Terima kasih! (id ' + j.id + ')';
  } catch (err) { $('hs').textContent = 'Gagal: ' + err; $('kirim').disabled = false; }
};
$('salin').onclick = async () => {
  try { await navigator.clipboard.writeText(salinan); }
  catch (e) {  // cadangan untuk browser yang menolak clipboard API
    const t = document.createElement('textarea'); t.value = salinan;
    document.body.appendChild(t); t.select(); document.execCommand('copy'); t.remove();
  }
  $('info').textContent = 'Tersalin. Tempel di chat.';
};
// Laporan untuk debugging: selalu bisa disalin, baik OCR berhasil maupun gagal.
function laporan(respon) {
  let t = '=== LAPORAN UJI OCR ===\\nversi server: __VERSI__\\nwaktu: ' + new Date().toString()
    + '\\nbrowser: ' + navigator.userAgent + '\\n' + $('fi').textContent + '\\nstatus: ' + $('st').textContent;
  if (respon) t += '\\n\\n=== TEKS OCR ===\\n' + respon.baris.join('\\n') + '\\n\\n=== HASIL PARSER ===\\n'
    + JSON.stringify(respon.gizi) + '\\n\\n=== POSISI BARIS ===\\n' + JSON.stringify(respon.baris_detail);
  salinan = t; $('salin').hidden = false;
}
$('f').onchange = async e => {
  $('salin').hidden = true; $('info').textContent = ''; $('smp').hidden = true;
  fotoTerakhir = null; msTerakhir = null; $('hs').textContent = ''; $('kirim').disabled = false;
  $('bp').value = $('bk').value = $('bt').value = $('bs').value = ''; $('btsat').value = 'g';
  const file = e.target.files[0]; if (!file) return;
  let respon = null;
  try {
    const kb = Math.round(file.size / 1024);
    $('fi').textContent = 'File: ' + (file.name || '(tanpa nama)') + ' | jenis: ' + (file.type || '(kosong)') + ' | ' + kb + ' KB';
    // HEIC tidak bisa ditampilkan browser: sembunyikan pratinjau (server tetap bisa membacanya)
    $('pv').onerror = () => { $('pv').hidden = true; $('fi').textContent += ' | pratinjau tidak bisa ditampilkan browser'; };
    $('pv').hidden = false; $('pv').src = URL.createObjectURL(file);
    $('tb').innerHTML = ''; $('raw').textContent = '';
    if (file.size === 0) { $('st').textContent = 'Gagal: file kosong (0 KB). Mungkin foto belum terunduh dari Google Photos/Drive.'; return; }
    $('st').textContent = 'memperkecil foto...';
    let blob;
    try { blob = await kecilkan(file); if (!blob) throw new Error('toBlob menghasilkan null'); }
    catch (err) {  // browser tidak bisa membuka foto (mis. HEIC): kirim file asli, server yang mengubahnya
      $('fi').textContent += ' | gagal diperkecil di browser (' + (err && err.name ? err.name + ': ' : '') + (err && err.message || err) + '), file asli dikirim';
      blob = file;
    }
    $('st').textContent = 'mengirim ' + Math.round(blob.size / 1024) + ' KB ke server...';
    const t0 = performance.now();
    const r = await fetch('/ocr', {method: 'POST', body: blob,
      headers: {'Content-Type': 'application/octet-stream', 'Authorization': 'Bearer ' + tokenGoogle}});
    const teks = await r.text();
    let j; try { j = JSON.parse(teks); } catch (e) { j = {detail: teks.slice(0, 300)}; }
    const total = Math.round(performance.now() - t0);
    if (r.status === 401) {  // token habis masa berlakunya atau ditolak: minta login ulang
      tokenGoogle = ''; $('ambil').hidden = true;
      $('lg').textContent = 'Sesi login habis atau ditolak (' + (j.detail || '') + '). Tekan tombol login lagi, lalu pilih foto lagi.';
      $('st').textContent = 'HTTP 401: perlu login ulang'; return;
    }
    fotoTerakhir = blob; msTerakhir = total;  // foto yang sama dengan yang dikirim ke /ocr
    if (!r.ok) { $('st').textContent = 'HTTP ' + r.status + ' setelah ' + total + ' ms: ' + (j.detail || JSON.stringify(j)); return; }
    $('st').textContent = 'Selesai. Total ' + total + ' ms (OCR Azure ' + j.durasi_ocr_ms + ' ms)';
    isi(j.gizi);
    $('raw').textContent = j.baris.join('\\n') + '\\n\\n' + JSON.stringify(j.gizi, null, 1);
    respon = j;
  } catch (err) { $('st').textContent = 'Gagal: ' + err; }
  finally { laporan(respon); if (fotoTerakhir) $('smp').hidden = false; }
};
</script>
<!-- dimuat setelah script di atas supaya fungsi onCred sudah ada saat tombol login dibuat -->
<script src="https://accounts.google.com/gsi/client" async></script>
</body></html>"""


def _angka(v, wajib=False):
    """Angka benar dari tester: None (kalau opsional & kosong) atau float 0..10000."""
    if v in (None, ""):
        if wajib:
            raise HTTPException(422, "Karbohidrat yang benar wajib diisi")
        return None
    try:
        f = float(str(v).replace(",", "."))
    except ValueError:
        raise HTTPException(422, f"Bukan angka: {str(v)[:20]}")
    if not 0 <= f <= 10000:
        raise HTTPException(422, f"Angka di luar batas: {f}")
    return f


def _unggah(nama_file: dict):
    """Simpan beberapa file ke container sampel (private). Dipisah supaya mudah dipalsukan di tes."""
    from azure.storage.blob import BlobServiceClient, ContentSettings
    cont = BlobServiceClient.from_connection_string(SAMPEL_CONN).get_container_client(SAMPEL_CONTAINER)
    for nama, (data, jenis) in nama_file.items():
        cont.upload_blob(nama, data, overwrite=False, content_settings=ContentSettings(content_type=jenis))


@app.post("/sampel")
async def sampel(request: Request):
    """Simpan satu sampel uji. Hanya kalau tester menekan "Kirim sebagai sampel" (persetujuan eksplisit)."""
    if not (SAMPEL_CONN and SAMPEL_PASSCODE):
        raise HTTPException(503, "Penyimpanan sampel belum diatur di server")
    if int(request.headers.get("content-length") or 0) > MAX_GAMBAR * 2:
        raise HTTPException(413, "Sampel terlalu besar")
    body = await request.body()
    if len(body) > MAX_GAMBAR * 2:
        raise HTTPException(413, "Sampel terlalu besar")
    try:
        d = json.loads(body)
        assert isinstance(d, dict)
    except Exception:
        raise HTTPException(400, "Body harus JSON")
    # Bandingkan passcode dengan waktu konstan supaya tidak bisa ditebak lewat lama respons.
    if not hmac.compare_digest(str(d.get("passcode", "")).encode(), SAMPEL_PASSCODE.encode()):
        raise HTTPException(403, "Passcode salah")
    produk = re.sub(r"\s+", " ", str(d.get("produk", ""))).strip()[:60]
    if not produk:
        raise HTTPException(422, "Nama produk wajib diisi")
    # Nama folder: huruf kecil, angka, tanda minus (mis. "Roma Kelapa Cream" -> "roma-kelapa-cream")
    slug = re.sub(r"[^a-z0-9]+", "-", produk.lower()).strip("-")[:40] or "produk"
    benar = d.get("benar") or {}
    benar = {"karbohidrat_total": _angka(benar.get("karbohidrat_total"), wajib=True),
             "takaran_saji": _angka(benar.get("takaran_saji")),
             "takaran_saji_satuan": None,
             "sajian_per_kemasan": _angka(benar.get("sajian_per_kemasan"))}
    if benar["takaran_saji"] is not None:
        sat = str((d.get("benar") or {}).get("takaran_saji_satuan") or "g")
        if sat not in ("g", "ml"):
            raise HTTPException(422, "Satuan takaran saji harus g atau ml")
        benar["takaran_saji_satuan"] = sat
    inisial = re.sub(r"[^A-Za-z0-9 ]", "", str(d.get("inisial", "")))[:10]
    laporan = str(d.get("laporan", ""))[:200_000]
    ms_hp = d.get("ms_hp") if isinstance(d.get("ms_hp"), int) else None
    try:
        foto = base64.b64decode(d.get("foto_b64", ""), validate=True)
    except Exception:
        raise HTTPException(400, "foto_b64 tidak valid")
    if not foto or len(foto) > MAX_GAMBAR:
        raise HTTPException(413, "Foto kosong atau terlalu besar (maks 6 MB)")
    files = {}
    if _is_heic(foto):
        files["foto-asli.heic"] = (foto, "image/heic")
        try:
            foto = await run_in_threadpool(_heic_ke_jpeg, foto)
        except Exception as e:
            raise HTTPException(415, f"Foto HEIC tidak bisa dibuka: {e}")
    if foto[:3] == b"\xff\xd8\xff":
        files["foto.jpg"] = (foto, "image/jpeg")
    elif foto[:8] == b"\x89PNG\r\n\x1a\n":
        files["foto.png"] = (foto, "image/png")
    else:
        raise HTTPException(415, "Hanya gambar JPEG, PNG, atau HEIC")
    waktu = datetime.now(timezone.utc)
    sid = waktu.strftime("%Y%m%d-%H%M%S") + "-" + slug + "-" + uuid.uuid4().hex[:4]
    meta = {"id": sid, "waktu_utc": waktu.isoformat(timespec="seconds"), "versi_server": VERSI,
            "produk": produk, "inisial": inisial, "benar": benar, "ms_hp": ms_hp,
            "browser": request.headers.get("user-agent", "")[:300], "laporan": laporan}
    files["sampel.json"] = (json.dumps(meta, ensure_ascii=False, indent=1).encode(), "application/json")
    await run_in_threadpool(_unggah, {f"{sid}/{k}": v for k, v in files.items()})
    log.info("sampel disimpan: %s", sid)
    return {"id": sid}


@app.get("/ocr", response_class=HTMLResponse)
def ocr_page():
    if not GOOGLE_CLIENT_ID:
        return HTMLResponse("<p>GOOGLE_CLIENT_ID belum diset di server, jadi login (dan OCR) belum bisa dipakai.</p>")
    return HTMLResponse(OCR_PAGE.replace("__VERSI__", VERSI).replace("__CID__", html.escape(GOOGLE_CLIENT_ID)))
