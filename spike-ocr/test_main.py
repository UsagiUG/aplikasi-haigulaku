"""Uji endpoint /ocr dengan Azure dipalsukan (tidak butuh kunci). Jalankan: python -m pytest -q"""
import importlib
import os

from fastapi.testclient import TestClient

os.environ["AZURE_VISION_ENDPOINT"] = "https://contoh.cognitiveservices.azure.com/"
os.environ["AZURE_VISION_KEY"] = "kunci-palsu"
os.environ["VERSI"] = "a1b2c3d"
os.environ["GOOGLE_CLIENT_ID"] = "contoh.apps.googleusercontent.com"
import main  # noqa: E402

importlib.reload(main)
TOKEN_SAH = "token-sah-" + "x" * 30


def verifikasi_palsu(token):
    """Pengganti verifikasi Google: hanya TOKEN_SAH yang diterima."""
    if token != TOKEN_SAH:
        raise main.HTTPException(401, "ID token tidak sah")
    return {"sub": "123", "email": "penguji@example.com", "email_verified": True}


main.app.dependency_overrides[main.ambil_pemverifikasi] = lambda: verifikasi_palsu
# Semua permintaan memakai token sah, kecuali test login di bawah yang memakai klien sendiri.
client = TestClient(main.app, headers={"Authorization": "Bearer " + TOKEN_SAH})
tanpa_login = TestClient(main.app)
JPEG = b"\xff\xd8\xff\xe0" + b"0" * 100


class FakeResp:
    def __init__(self, status, body=None, headers=None):
        self.status_code, self._body, self.headers, self.text = status, body, headers or {}, ""

    def json(self):
        return self._body


HASIL = {"status": "succeeded", "analyzeResult": {"readResults": [{"lines": [
    {"text": "Karbohidrat total", "boundingBox": [0, 0, 200, 0, 200, 30, 0, 30]},
    {"text": "21 g", "boundingBox": [300, 1, 350, 1, 350, 31, 300, 31]}]}]}}


def test_ocr_ok(monkeypatch):
    seen = {}

    def fake_post(url, **kw):
        seen["url"] = url
        return FakeResp(202, headers={"Operation-Location": "https://contoh/hasil/1"})
    polls = iter([FakeResp(200, {"status": "running"}), FakeResp(200, HASIL)])
    monkeypatch.setattr(main.requests, "post", fake_post)
    monkeypatch.setattr(main.requests, "get", lambda url, **kw: next(polls))
    monkeypatch.setattr(main.time, "sleep", lambda s: None)
    r = client.post("/ocr", content=JPEG, headers={"Content-Type": "application/octet-stream"})
    assert r.status_code == 200, r.text
    assert r.json()["gizi"]["karbohidrat_total"]["nilai"] == 21
    assert seen["url"] == "https://contoh.cognitiveservices.azure.com/vision/v3.2/read/analyze"


def test_azure_menolak(monkeypatch):
    monkeypatch.setattr(main.requests, "post", lambda url, **kw: FakeResp(401))
    assert client.post("/ocr", content=JPEG).status_code == 502


def test_bukan_gambar_ditolak():
    assert client.post("/ocr", content=b"<html>bukan gambar</html>").status_code == 415


def test_terlalu_besar_ditolak():
    assert client.post("/ocr", content=JPEG + b"0" * (6 * 1024 * 1024)).status_code == 413


def test_halaman_dan_health():
    assert client.get("/ocr").status_code == 200
    assert main.VERSI in client.get("/ocr").text
    assert "contoh.apps.googleusercontent.com" in client.get("/ocr").text  # tombol login Google
    assert client.get("/health").json()["versi"] == "a1b2c3d"
    assert client.get("/health").json()["ocr_set"] is True


def test_heic_diubah_ke_jpeg(monkeypatch):
    import io
    from PIL import Image
    import pillow_heif
    buf = io.BytesIO()
    pillow_heif.from_pillow(Image.new("RGB", (3000, 1000), "white")).save(buf, format="HEIF")
    heic = buf.getvalue()
    assert main._is_heic(heic)
    terkirim = {}

    def fake_post(url, data=None, **kw):
        terkirim["data"] = data
        return FakeResp(202, headers={"Operation-Location": "https://contoh/hasil/1"})
    monkeypatch.setattr(main.requests, "post", fake_post)
    monkeypatch.setattr(main.requests, "get", lambda url, **kw: FakeResp(200, HASIL))
    r = client.post("/ocr", content=heic)
    assert r.status_code == 200, r.text
    assert terkirim["data"][:3] == b"\xff\xd8\xff"  # yang dikirim ke Azure sudah JPEG
    assert Image.open(io.BytesIO(terkirim["data"])).size == (2000, 667)


def test_heic_rusak_ditolak():
    assert client.post("/ocr", content=b"\0\0\0\x18ftypheic" + b"0" * 50).status_code == 415


# ---------- login di /ocr (spec bagian 2: OCR hanya untuk pengguna yang sudah login) ----------
def _azure_tidak_boleh_dipanggil(monkeypatch):
    def gagal(*a, **kw):
        raise AssertionError("Azure tidak boleh dipanggil tanpa login sah")
    monkeypatch.setattr(main.requests, "post", gagal)


def test_ocr_tanpa_token_ditolak(monkeypatch):
    _azure_tidak_boleh_dipanggil(monkeypatch)
    r = tanpa_login.post("/ocr", content=JPEG)
    assert r.status_code == 401 and r.headers["WWW-Authenticate"] == "Bearer"


def test_ocr_token_tidak_sah_ditolak(monkeypatch):
    _azure_tidak_boleh_dipanggil(monkeypatch)
    for header in ("Bearer token-palsu-" + "y" * 30, "Bearer pendek", "Basic " + TOKEN_SAH):
        r = tanpa_login.post("/ocr", content=JPEG, headers={"Authorization": header})
        assert r.status_code == 401, header


def test_verifikasi_tanpa_client_id(monkeypatch):
    monkeypatch.setattr(main, "GOOGLE_CLIENT_ID", "")
    try:
        main.verifikasi_token_google(TOKEN_SAH)
        assert False, "seharusnya 503"
    except main.HTTPException as e:
        assert e.status_code == 503


def test_verifikasi_email_belum_terverifikasi(monkeypatch):
    monkeypatch.setattr(main.id_token, "verify_oauth2_token",
                        lambda *a, **kw: {"sub": "1", "email_verified": False})
    try:
        main.verifikasi_token_google(TOKEN_SAH)
        assert False, "seharusnya 401"
    except main.HTTPException as e:
        assert e.status_code == 401


def test_verifikasi_token_ditolak_google(monkeypatch):
    def tolak(*a, **kw):
        raise ValueError("Token expired")
    monkeypatch.setattr(main.id_token, "verify_oauth2_token", tolak)
    try:
        main.verifikasi_token_google(TOKEN_SAH)
        assert False, "seharusnya 401"
    except main.HTTPException as e:
        assert e.status_code == 401


def test_auth_google():
    r = tanpa_login.post("/auth/google", json={"id_token": TOKEN_SAH})
    assert r.status_code == 200 and r.json()["sub"] == "123"
    assert tanpa_login.post("/auth/google", json={"id_token": "token-palsu-" + "y" * 30}).status_code == 401


# ---------- /sampel ----------
import base64  # noqa: E402
import json  # noqa: E402


def _sampel(monkeypatch, body, passcode="kode-tim"):
    monkeypatch.setattr(main, "SAMPEL_CONN", "palsu")
    monkeypatch.setattr(main, "SAMPEL_PASSCODE", passcode)
    tersimpan = {}
    monkeypatch.setattr(main, "_unggah", lambda files: tersimpan.update(files))
    return client.post("/sampel", content=json.dumps(body)), tersimpan


def _body(**kw):
    b = {"passcode": "kode-tim", "produk": "  Roma Kelapa Cream ", "foto_b64": base64.b64encode(JPEG).decode(), "inisial": "GP!",
         "ms_hp": 1234, "laporan": "=== LAPORAN ===", "benar": {"karbohidrat_total": "4", "sajian_per_kemasan": "27,5"}}
    b.update(kw)
    return b


def test_sampel_belum_diatur():
    assert client.post("/sampel", content="{}").status_code == 503


def test_sampel_kode_salah(monkeypatch):
    r, simpan = _sampel(monkeypatch, _body(passcode="tebak"))
    assert r.status_code == 403 and not simpan


def test_sampel_ok(monkeypatch):
    r, simpan = _sampel(monkeypatch, _body())
    assert r.status_code == 200, r.text
    sid = r.json()["id"]
    assert "-roma-kelapa-cream-" in sid
    assert set(simpan) == {f"{sid}/foto.jpg", f"{sid}/sampel.json"}
    meta = json.loads(simpan[f"{sid}/sampel.json"][0])
    assert meta["benar"] == {"karbohidrat_total": 4.0, "takaran_saji": None, "takaran_saji_satuan": None,
                             "sajian_per_kemasan": 27.5}
    assert meta["produk"] == "Roma Kelapa Cream"
    assert meta["inisial"] == "GP" and meta["ms_hp"] == 1234 and meta["versi_server"] == "a1b2c3d"


def test_sampel_heic_simpan_asli_dan_jpeg(monkeypatch):
    import io
    from PIL import Image
    import pillow_heif
    buf = io.BytesIO()
    pillow_heif.from_pillow(Image.new("RGB", (100, 50), "white")).save(buf, format="HEIF")
    r, simpan = _sampel(monkeypatch, _body(foto_b64=base64.b64encode(buf.getvalue()).decode()))
    assert r.status_code == 200, r.text
    nama = {k.split("/")[1] for k in simpan}
    assert nama == {"foto-asli.heic", "foto.jpg", "sampel.json"}


def test_sampel_angka_tidak_valid(monkeypatch):
    for benar in ({}, {"karbohidrat_total": "abc"}, {"karbohidrat_total": "-1"}):
        r, simpan = _sampel(monkeypatch, _body(benar=benar))
        assert r.status_code == 422 and not simpan, benar


def test_sampel_bukan_gambar(monkeypatch):
    r, _ = _sampel(monkeypatch, _body(foto_b64=base64.b64encode(b"<html>").decode()))
    assert r.status_code == 415
    r, _ = _sampel(monkeypatch, _body(foto_b64="bukan base64!!"))
    assert r.status_code == 400


def test_sampel_tanpa_nama_produk(monkeypatch):
    r, simpan = _sampel(monkeypatch, _body(produk="   "))
    assert r.status_code == 422 and not simpan


def test_sampel_satuan_takaran(monkeypatch):
    r, simpan = _sampel(monkeypatch, _body(benar={"karbohidrat_total": "4", "takaran_saji": "200",
                                                  "takaran_saji_satuan": "ml"}))
    assert r.status_code == 200, r.text
    meta = json.loads(next(v for k, v in simpan.items() if k.endswith("sampel.json"))[0])
    assert meta["benar"]["takaran_saji"] == 200 and meta["benar"]["takaran_saji_satuan"] == "ml"
    r, simpan = _sampel(monkeypatch, _body(benar={"karbohidrat_total": "4", "takaran_saji": "5",
                                                  "takaran_saji_satuan": "sdm"}))
    assert r.status_code == 422 and not simpan
