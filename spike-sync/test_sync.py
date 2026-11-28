"""Test spike sinkronisasi. Jalankan dari folder spike-sync: python -m pytest

Verifikasi token Google diganti versi palsu HANYA di dalam test, lewat
app.dependency_overrides (bukan lewat variabel lingkungan), sesuai brief.
Waktu di test dihitung relatif terhadap jam sekarang, karena server menolak waktu
yang lebih dari 5 menit di depan jam server.
"""
import uuid
from datetime import datetime, timedelta, timezone

import pytest
from cachecontrol.adapter import CacheControlAdapter
from fastapi import HTTPException
from fastapi.testclient import TestClient

import main
from db import PenyimpananSQLite

TOKEN_A = "token-palsu-untuk-akun-A-000000"
TOKEN_B = "token-palsu-untuk-akun-B-000000"
AKUN = {TOKEN_A: "sub-akun-A", TOKEN_B: "sub-akun-B"}


def verifikasi_palsu(token: str) -> dict:
    if token not in AKUN:
        raise HTTPException(401, "ID token tidak sah")
    return {"sub": AKUN[token], "email": "uji@example.com", "email_verified": True}


def jam(menit: float = 0) -> str:
    """Waktu sekarang ditambah `menit` (negatif = yang lalu), dalam format ISO dengan Z."""
    w = datetime.now(timezone.utc) + timedelta(minutes=menit)
    return w.strftime("%Y-%m-%dT%H:%M:%S.%fZ")


@pytest.fixture
def klien(tmp_path):
    db = PenyimpananSQLite(str(tmp_path / "uji.db"))
    main.app.dependency_overrides[main.ambil_pemverifikasi] = lambda: verifikasi_palsu
    main.app.dependency_overrides[main.ambil_penyimpanan] = lambda: db
    yield TestClient(main.app)
    main.app.dependency_overrides.clear()


def kepala(token):
    return {"Authorization": f"Bearer {token}"}


def entri(id_=None, diubah=None, dihapus=None, karbo=54.5, nama="Nasi goreng"):
    return {
        "id": id_ or str(uuid.uuid4()),
        "tanggal": jam()[:10],
        "nama_makanan": nama,
        "karbohidrat_g": karbo,
        "sumber": "manual",
        "diubah_pada": diubah or jam(-60),
        "dihapus_pada": dihapus,
    }


def kirim(klien, token, *daftar):
    return klien.post("/sync/entri", json={"entri": list(daftar)}, headers=kepala(token))


def pulihkan(klien, token):
    r = klien.get("/sync/pulihkan", headers=kepala(token))
    assert r.status_code == 200
    return r.json()


def atur(klien, nilai, waktu, token=TOKEN_A):
    return klien.put("/sync/pengaturan", headers=kepala(token),
                     json={"jenis_batas": "kustom", "nilai_batas_g": nilai, "diubah_pada": waktu})


# 1. Entri baru
def test_entri_baru_diterima_dan_bisa_dipulihkan(klien):
    e = entri()
    r = kirim(klien, TOKEN_A, e)
    assert r.status_code == 200
    assert r.json() == {"diterima": [e["id"]], "diabaikan": []}
    data = pulihkan(klien, TOKEN_A)
    assert len(data["entri"]) == 1
    assert data["entri"][0]["nama_makanan"] == "Nasi goreng"
    assert data["entri"][0]["karbohidrat_g"] == 54.5


# 2. Kirim ulang (idempoten)
def test_kirim_ulang_aman_tidak_dobel(klien):
    e = entri()
    kirim(klien, TOKEN_A, e)
    r = kirim(klien, TOKEN_A, e)
    assert r.json() == {"diterima": [e["id"]], "diabaikan": []}
    assert len(pulihkan(klien, TOKEN_A)["entri"]) == 1


# 3. Yang lebih lama diabaikan, yang lebih baru menang
def test_versi_lebih_lama_diabaikan(klien):
    id_ = str(uuid.uuid4())
    kirim(klien, TOKEN_A, entri(id_, diubah=jam(-30), karbo=60))
    r = kirim(klien, TOKEN_A, entri(id_, diubah=jam(-90), karbo=10))
    assert r.json() == {"diterima": [], "diabaikan": [id_]}
    assert pulihkan(klien, TOKEN_A)["entri"][0]["karbohidrat_g"] == 60


def test_versi_lebih_baru_menimpa(klien):
    id_ = str(uuid.uuid4())
    kirim(klien, TOKEN_A, entri(id_, diubah=jam(-90), karbo=10))
    r = kirim(klien, TOKEN_A, entri(id_, diubah=jam(-30), karbo=60))
    assert r.json()["diterima"] == [id_]
    assert pulihkan(klien, TOKEN_A)["entri"][0]["karbohidrat_g"] == 60


def test_zona_waktu_berbeda_dibandingkan_dengan_benar(klien):
    id_ = str(uuid.uuid4())
    kirim(klien, TOKEN_A, entri(id_, diubah=jam(-30), karbo=60))
    # Waktu yang sama dengan 1 jam lalu, ditulis dalam WIB (+07:00): tetap lebih lama.
    satu_jam_lalu_wib = (datetime.now(timezone(timedelta(hours=7))) - timedelta(hours=1)).isoformat()
    r = kirim(klien, TOKEN_A, entri(id_, diubah=satu_jam_lalu_wib, karbo=10))
    assert r.json()["diabaikan"] == [id_]


# 4. Hapus lalu pulihkan: tetap terhapus
def test_hapus_lalu_pulihkan_tetap_terhapus(klien):
    e = entri(diubah=jam(-60))
    kirim(klien, TOKEN_A, e)
    hapus = dict(e, diubah_pada=jam(-10), dihapus_pada=jam(-10))
    assert kirim(klien, TOKEN_A, hapus).json()["diterima"] == [e["id"]]
    data = pulihkan(klien, TOKEN_A)
    assert len(data["entri"]) == 1
    terhapus = data["entri"][0]
    assert terhapus["dihapus_pada"] is not None
    # Isi entri terhapus tidak disimpan lagi di server
    assert terhapus["nama_makanan"] is None and terhapus["karbohidrat_g"] is None


def test_entri_terhapus_tidak_bisa_hidup_lagi(klien):
    e = entri()
    kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-30), dihapus_pada=jam(-30)))
    # Perangkat lain dengan jam tertinggal mengirim versi tidak terhapus yang "lebih baru"
    r = kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-1)))
    assert r.json()["diabaikan"] == [e["id"]]
    assert pulihkan(klien, TOKEN_A)["entri"][0]["dihapus_pada"] is not None


def test_kirim_ulang_penghapusan_tetap_diterima(klien):
    e = entri()
    hapus = dict(e, diubah_pada=jam(-10), dihapus_pada=jam(-10))
    kirim(klien, TOKEN_A, hapus)
    assert kirim(klien, TOKEN_A, hapus).json()["diterima"] == [e["id"]]


# 5. Akun A tidak bisa melihat atau mengubah data akun B
def test_akun_a_tidak_bisa_melihat_data_akun_b(klien):
    e = entri(nama="Rahasia B", diubah=jam(-60))
    kirim(klien, TOKEN_B, e)
    assert pulihkan(klien, TOKEN_A)["entri"] == []
    # id sama dari akun A menjadi entri terpisah, tidak menimpa milik B
    kirim(klien, TOKEN_A, dict(e, nama_makanan="Punya A", diubah_pada=jam(-1)))
    assert pulihkan(klien, TOKEN_B)["entri"][0]["nama_makanan"] == "Rahasia B"


# 6. Token tidak sah: 401
@pytest.mark.parametrize("cara", ["tanpa_header", "token_palsu", "bukan_bearer"])
def test_token_tidak_sah_ditolak_401(klien, cara):
    headers = {
        "tanpa_header": {},
        "token_palsu": kepala("token-asal-asalan-yang-tidak-dikenal"),
        "bukan_bearer": {"Authorization": f"Basic {TOKEN_A}"},
    }[cara]
    for method, url, body in [
        ("POST", "/sync/entri", {"entri": [entri()]}),
        ("PUT", "/sync/pengaturan", {"jenis_batas": "standar", "nilai_batas_g": 130, "diubah_pada": jam(-1)}),
        ("GET", "/sync/pulihkan", None),
    ]:
        r = klien.request(method, url, json=body, headers=headers)
        assert r.status_code == 401, (cara, url)


# Pengaturan: yang lebih baru menang
def test_pengaturan_yang_lebih_baru_menang(klien):
    baru, lama = jam(-10), jam(-60)
    assert atur(klien, 130, baru).json() == {"status": "diterima"}
    assert atur(klien, 100, lama).json() == {"status": "diabaikan"}
    assert atur(klien, 130, baru).json() == {"status": "diterima"}  # kirim ulang
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["nilai_batas_g"] == 130


# Masukan review no. 1: nama makanan boleh kosong (software requirements)
@pytest.mark.parametrize("nama", [None, "", "   "])
def test_nama_makanan_boleh_kosong(klien, nama):
    e = entri(nama=nama)
    assert kirim(klien, TOKEN_A, e).json()["diterima"] == [e["id"]]
    assert pulihkan(klien, TOKEN_A)["entri"][0]["nama_makanan"] is None


def test_kolom_nama_makanan_boleh_tidak_dikirim(klien):
    e = entri()
    del e["nama_makanan"]
    assert kirim(klien, TOKEN_A, e).status_code == 200


# Masukan review no. 2: kunci publik Google disimpan (cache)
def test_permintaan_ke_google_memakai_cache():
    sesi = main._google_request.session
    assert isinstance(sesi.get_adapter("https://www.googleapis.com/oauth2/v1/certs"), CacheControlAdapter)


# Masukan review no. 3: jam HP di masa depan tidak boleh mengunci data
def test_pengaturan_tahun_2099_ditolak_dan_tidak_mengunci(klien):
    assert atur(klien, 50, "2099-01-01T00:00:00Z").status_code == 422
    # Perubahan yang benar sesudahnya tetap diterima
    assert atur(klien, 130, jam(-1)).json() == {"status": "diterima"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["nilai_batas_g"] == 130


def test_selisih_jam_kecil_masih_diterima(klien):
    assert atur(klien, 130, jam(4)).json() == {"status": "diterima"}


@pytest.mark.parametrize("kolom", ["diubah_pada", "dihapus_pada"])
def test_entri_dengan_waktu_masa_depan_ditolak(klien, kolom):
    e = entri()
    e[kolom] = jam(10)
    assert kirim(klien, TOKEN_A, e).status_code == 422


# Validasi isian: ditolak 422 sebelum masuk database
@pytest.mark.parametrize("ubah", [
    {"karbohidrat_g": 2000},
    {"karbohidrat_g": -1},
    {"sumber": "lainnya"},
    {"id": "bukan-uuid"},
    {"nama_makanan": "x" * 101},
    {"diubah_pada": "2026-11-28T07:00:00"},  # tanpa zona waktu
    {"kolom_asing": "x"},
])
def test_isian_tidak_valid_ditolak_422(klien, ubah):
    r = kirim(klien, TOKEN_A, dict(entri(), **ubah))
    assert r.status_code == 422


def test_terlalu_banyak_entri_ditolak_422(klien):
    r = kirim(klien, TOKEN_A, *[entri() for _ in range(501)])
    assert r.status_code == 422
