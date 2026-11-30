"""Test spike sinkronisasi. Jalankan dari folder spike-sync: python -m pytest

Verifikasi token Google diganti versi palsu HANYA di dalam test, lewat
app.dependency_overrides (bukan lewat variabel lingkungan), sesuai brief.
Jam server juga diganti jam tetap (JAM_SERVER) lewat dependency_overrides, supaya hasil
koreksi waktu metode Airship (K-23) bisa dihitung pasti.
"""
import uuid
from datetime import datetime, timedelta, timezone

import pytest
from cachecontrol.adapter import CacheControlAdapter
from fastapi import HTTPException
from fastapi.testclient import TestClient

import main
from db import PenyimpananSQLite
from model import koreksi_waktu

TOKEN_A = "token-palsu-untuk-akun-A-000000"
TOKEN_B = "token-palsu-untuk-akun-B-000000"
AKUN = {TOKEN_A: "sub-akun-A", TOKEN_B: "sub-akun-B"}


def verifikasi_palsu(token: str) -> dict:
    if token not in AKUN:
        raise HTTPException(401, "ID token tidak sah")
    return {"sub": AKUN[token], "email": "uji@example.com", "email_verified": True}


# 10.00 UTC = 17.00 WIB
JAM_SERVER = datetime(2026, 11, 30, 10, 0, tzinfo=timezone.utc)


def jam(menit: float = 0, dasar: datetime = JAM_SERVER) -> str:
    """JAM_SERVER ditambah `menit` (negatif = yang lalu), dalam format ISO dengan Z."""
    return (dasar + timedelta(minutes=menit)).strftime("%Y-%m-%dT%H:%M:%S.%fZ")


@pytest.fixture
def klien(tmp_path):
    db = PenyimpananSQLite(str(tmp_path / "uji.db"))
    main.app.dependency_overrides[main.ambil_pemverifikasi] = lambda: verifikasi_palsu
    main.app.dependency_overrides[main.ambil_penyimpanan] = lambda: db
    main.app.dependency_overrides[main.jam_server] = lambda: JAM_SERVER
    yield TestClient(main.app)
    main.app.dependency_overrides.clear()


def kepala(token):
    return {"Authorization": f"Bearer {token}"}


def entri(id_=None, diubah=None, dihapus=None, karbo=54.5, nama="Nasi goreng", dikirim=None,
          tanggal="2026-11-30", zona="+07:00"):
    """Bawaan: jam HP benar dan langsung terkirim (dikirim_pada = JAM_SERVER)."""
    return {
        "id": id_ or str(uuid.uuid4()),
        "tanggal": tanggal,
        "nama_makanan": nama,
        "karbohidrat_g": karbo,
        "sumber": "manual",
        "diubah_pada": diubah or jam(-60),
        "dihapus_pada": dihapus,
        "dikirim_pada": dikirim or jam(),
        "zona_waktu": zona,
    }


def kirim(klien, token, *daftar):
    return klien.post("/sync/entri", json={"entri": list(daftar)}, headers=kepala(token))


def pulihkan(klien, token):
    r = klien.get("/sync/pulihkan", headers=kepala(token))
    assert r.status_code == 200
    return r.json()


def atur(klien, nilai, waktu, token=TOKEN_A, dikirim=None):
    return klien.put("/sync/pengaturan", headers=kepala(token),
                     json={"jenis_batas": "kustom", "nilai_batas_g": nilai, "diubah_pada": waktu,
                           "dikirim_pada": dikirim or jam()})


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


# 3. Entri tidak bisa diubah: id yang sudah ada dan bukan penghapusan = kiriman ulang (K-23)
def test_kiriman_ulang_tidak_membandingkan_waktu_dan_tidak_mengubah(klien):
    id_ = str(uuid.uuid4())
    kirim(klien, TOKEN_A, entri(id_, diubah=jam(-30), karbo=60))
    for waktu in (jam(-90), jam(-1)):  # lebih lama atau lebih baru: sama saja
        r = kirim(klien, TOKEN_A, entri(id_, diubah=waktu, karbo=10))
        assert r.json() == {"diterima": [id_], "diabaikan": []}
    data = pulihkan(klien, TOKEN_A)["entri"][0]
    assert data["karbohidrat_g"] == 60 and data["diubah_pada"] == jam(-30)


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
    # Perangkat lain yang belum tahu penghapusan mengirim versi tidak terhapus: kiriman ulang
    r = kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-1)))
    assert r.json()["diterima"] == [e["id"]]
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
        ("PUT", "/sync/pengaturan", {"jenis_batas": "standar", "nilai_batas_g": 130, "diubah_pada": jam(-1),
                                     "dikirim_pada": jam()}),
        ("GET", "/sync/pulihkan", None),
    ]:
        r = klien.request(method, url, json=body, headers=headers)
        assert r.status_code == 401, (cara, url)


# Pengaturan: waktu terkoreksi yang lebih baru menang
def test_pengaturan_yang_lebih_baru_menang(klien):
    baru, lama = jam(-10), jam(-60)
    assert atur(klien, 130, baru).json() == {"status": "diterima"}
    assert atur(klien, 100, lama).json() == {"status": "diabaikan"}
    # Tanpa penanganan kiriman ulang khusus (K-23): waktu sama tidak lebih baru
    assert atur(klien, 130, baru).json() == {"status": "diabaikan"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["nilai_batas_g"] == 130


def test_pengaturan_zona_waktu_berbeda_dibandingkan_dengan_benar(klien):
    atur(klien, 130, jam(-30))
    # Waktu yang sama dengan 1 jam lalu, ditulis dalam WIB (+07:00): tetap lebih lama.
    satu_jam_lalu_wib = (JAM_SERVER - timedelta(hours=1)).astimezone(timezone(timedelta(hours=7))).isoformat()
    assert atur(klien, 100, satu_jam_lalu_wib).json() == {"status": "diabaikan"}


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


# Metode Airship (K-23): jam HP dikoreksi, bukan ditolak
def test_koreksi_waktu_rumus():
    s = JAM_SERVER
    # selisih kirim - kejadian 30 menit
    assert koreksi_waktu(s + timedelta(hours=2), s + timedelta(hours=2, minutes=30), s) == s - timedelta(minutes=30)
    # dikirim_pada lebih awal dari kejadian: dibatasi jam server
    assert koreksi_waktu(s, s - timedelta(hours=1), s) == s


def test_jam_hp_maju_dikoreksi(klien):
    # Jam HP maju 2 jam. Entri dicatat 30 menit lalu (jam asli), dikirim sekarang.
    maju = JAM_SERVER + timedelta(hours=2)
    e = entri(diubah=jam(-30, maju), dikirim=jam(0, maju))
    assert kirim(klien, TOKEN_A, e).json()["diterima"] == [e["id"]]
    assert pulihkan(klien, TOKEN_A)["entri"][0]["diubah_pada"] == jam(-30)


def test_jam_hp_tahun_2099_tidak_ditolak_dan_tidak_mengunci(klien):
    hp = datetime(2099, 1, 1, tzinfo=timezone.utc)
    assert atur(klien, 50, jam(-1, hp), dikirim=jam(0, hp)).json() == {"status": "diterima"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["diubah_pada"] == jam(-1)
    # Perubahan yang benar sesudahnya tetap menang
    assert atur(klien, 130, jam(-0.5)).json() == {"status": "diterima"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["nilai_batas_g"] == 130


def test_jam_hp_mundur_perubahan_batas_tetap_menang(klien):
    # HP B (jam benar) mengatur batas 60 menit lalu. HP A (jam mundur 3 jam) mengatur 10 menit lalu.
    atur(klien, 120, jam(-60))
    mundur = JAM_SERVER - timedelta(hours=3)
    assert atur(klien, 150, jam(-10, mundur), dikirim=jam(0, mundur)).json() == {"status": "diterima"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["nilai_batas_g"] == 150


def test_dua_hp_offline_waktu_kejadian_yang_menang_bukan_urutan_tiba(klien):
    # B mengubah 60 menit lalu dan tiba lebih dulu; A mengubah 120 menit lalu dan tiba belakangan.
    assert atur(klien, 120, jam(-60)).json() == {"status": "diterima"}
    assert atur(klien, 150, jam(-120)).json() == {"status": "diabaikan"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["nilai_batas_g"] == 120


def test_waktu_kejadian_setelah_waktu_kirim_dibatasi_jam_server(klien):
    # Jam HP dimundurkan setelah perubahan: dikirim_pada lebih awal dari diubah_pada.
    assert atur(klien, 150, jam(30), dikirim=jam(-30)).json() == {"status": "diterima"}
    assert pulihkan(klien, TOKEN_A)["pengaturan"]["diubah_pada"] == jam(0)


def test_penghapusan_dikoreksi(klien):
    e = entri(diubah=jam(-60))
    kirim(klien, TOKEN_A, e)
    maju = JAM_SERVER + timedelta(hours=5)
    kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-10, maju), dihapus_pada=jam(-10, maju), dikirim_pada=jam(0, maju)))
    terhapus = pulihkan(klien, TOKEN_A)["entri"][0]
    assert terhapus["dihapus_pada"] == jam(-10) and terhapus["diubah_pada"] == jam(-10)


# tanggal entri dihitung dari waktu terkoreksi dalam zona HP bila koreksinya > 5 menit (K-23)
def test_tanggal_dihitung_ulang_bila_koreksi_lebih_dari_5_menit(klien):
    # 16.30 UTC = 23.30 WIB tanggal 30. Jam HP maju 2 jam, jadi HP mencatat tanggal 1 Desember.
    s = datetime(2026, 11, 30, 16, 30, tzinfo=timezone.utc)
    main.app.dependency_overrides[main.jam_server] = lambda: s
    maju = s + timedelta(hours=2)
    e = entri(diubah=jam(-1, maju), dikirim=jam(0, maju), tanggal="2026-12-01")
    kirim(klien, TOKEN_A, e)
    assert pulihkan(klien, TOKEN_A)["entri"][0]["tanggal"] == "2026-11-30"


def test_tanggal_dari_hp_dipakai_bila_koreksi_kecil(klien):
    # Jam HP maju 3 menit tepat setelah tengah malam: tanggal HP tetap dipakai (keterbatasan).
    s = datetime(2026, 11, 30, 16, 58, tzinfo=timezone.utc)  # 23.58 WIB
    main.app.dependency_overrides[main.jam_server] = lambda: s
    maju = s + timedelta(minutes=3)
    e = entri(diubah=jam(0, maju), dikirim=jam(0, maju), tanggal="2026-12-01")
    kirim(klien, TOKEN_A, e)
    assert pulihkan(klien, TOKEN_A)["entri"][0]["tanggal"] == "2026-12-01"


def test_tanggal_memakai_zona_waktu_hp(klien):
    # Waktu yang sama (16.30 UTC) jatuh pada tanggal berbeda di zona berbeda.
    s = datetime(2026, 11, 30, 16, 30, tzinfo=timezone.utc)
    main.app.dependency_overrides[main.jam_server] = lambda: s
    mundur = s - timedelta(hours=10)
    for zona, tanggal in (("+07:00", "2026-11-30"), ("+09:00", "2026-12-01"), ("-03:30", "2026-11-30")):
        e = entri(diubah=jam(-1, mundur), dikirim=jam(0, mundur), tanggal="2026-11-29", zona=zona)
        kirim(klien, TOKEN_A, e)
        hasil = {x["id"]: x["tanggal"] for x in pulihkan(klien, TOKEN_A)["entri"]}
        assert hasil[e["id"]] == tanggal, zona


# Validasi isian: ditolak 422 sebelum masuk database
@pytest.mark.parametrize("ubah", [
    {"karbohidrat_g": 2000},
    {"karbohidrat_g": -1},
    {"sumber": "lainnya"},
    {"id": "bukan-uuid"},
    {"nama_makanan": "x" * 101},
    {"diubah_pada": "2026-11-28T07:00:00"},  # tanpa zona waktu
    {"dikirim_pada": None},
    {"zona_waktu": "+7:00"},
    {"zona_waktu": "+15:00"},
    {"zona_waktu": "+07:60"},
    {"zona_waktu": "Asia/Jakarta"},
    {"kolom_asing": "x"},
])
def test_isian_tidak_valid_ditolak_422(klien, ubah):
    r = kirim(klien, TOKEN_A, dict(entri(), **ubah))
    assert r.status_code == 422


def test_terlalu_banyak_entri_ditolak_422(klien):
    r = kirim(klien, TOKEN_A, *[entri() for _ in range(501)])
    assert r.status_code == 422


@pytest.mark.parametrize("kolom", ["dikirim_pada", "zona_waktu"])
def test_entri_tanpa_kolom_k23_ditolak_422(klien, kolom):
    e = entri()
    del e[kolom]
    assert kirim(klien, TOKEN_A, e).status_code == 422


def test_pengaturan_tanpa_dikirim_pada_ditolak_422(klien):
    r = klien.put("/sync/pengaturan", headers=kepala(TOKEN_A),
                  json={"jenis_batas": "kustom", "nilai_batas_g": 100, "diubah_pada": jam(-1)})
    assert r.status_code == 422
