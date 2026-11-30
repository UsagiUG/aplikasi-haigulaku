"""Test cek berkala: GET /sync/perubahan (K-20). Jalankan: python -m pytest

Daftar test mengikuti "Test minimal di server" di akhir K-20.
"""
import uuid
from datetime import datetime, timedelta, timezone

import pytest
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
        "sumber": "menu",
        "diubah_pada": diubah or jam(-60),
        "dihapus_pada": dihapus,
        "dikirim_pada": jam(),  # jam HP benar dan langsung terkirim
        "zona_waktu": "+07:00",
    }


def kirim(klien, token, *daftar):
    r = klien.post("/sync/entri", json={"entri": list(daftar)}, headers=kepala(token))
    assert r.status_code == 200
    return r.json()


def atur(klien, nilai, waktu, token=TOKEN_A):
    r = klien.put("/sync/pengaturan", headers=kepala(token),
                  json={"jenis_batas": "kustom", "nilai_batas_g": nilai, "diubah_pada": waktu,
                        "dikirim_pada": jam()})
    assert r.status_code == 200
    return r.json()


def perubahan(klien, sejak="0", batas=None, token=TOKEN_A, status=200):
    params = {"sejak": sejak}
    if batas is not None:
        params["batas"] = batas
    r = klien.get("/sync/perubahan", params=params, headers=kepala(token))
    assert r.status_code == status, r.text
    return r.json()


# 1. Halaman pertama dari 0
def test_halaman_pertama_dari_nol(klien):
    e1, e2 = entri(), entri()
    kirim(klien, TOKEN_A, e1, e2)
    data = perubahan(klien, "0")
    assert [e["id"] for e in data["entri"]] == [e1["id"], e2["id"]]  # urut nomor naik
    assert data["penanda"] == "2"
    assert data["masih_ada"] is False
    assert data["pengaturan"] is None


def test_sejak_kosong_sama_dengan_dari_awal(klien):
    kirim(klien, TOKEN_A, entri())
    assert perubahan(klien, "")["penanda"] == "1"


def test_penanda_berupa_teks(klien):
    kirim(klien, TOKEN_A, entri())
    assert isinstance(perubahan(klien, "0")["penanda"], str)


# 2. Pembagian halaman dengan masih_ada
def test_pembagian_halaman(klien):
    ids = [e["id"] for e in [entri() for _ in range(5)]]
    kirim(klien, TOKEN_A, *[entri(i) for i in ids])
    terkumpul, penanda, halaman = [], "0", 0
    while True:
        data = perubahan(klien, penanda, batas=2)
        terkumpul += [e["id"] for e in data["entri"]]
        penanda = data["penanda"]
        halaman += 1
        if not data["masih_ada"]:
            break
    assert halaman == 3
    assert terkumpul == ids
    assert penanda == "5"


def test_batas_bawaan_200(klien):
    for _ in range(3):  # 3 x 100 = 300 entri
        kirim(klien, TOKEN_A, *[entri() for _ in range(100)])
    data = perubahan(klien, "0")
    assert len(data["entri"]) == 200
    assert data["masih_ada"] is True


# 3. Penanda tidak berubah bila tidak ada perubahan
def test_penanda_tetap_bila_tidak_ada_perubahan(klien):
    kirim(klien, TOKEN_A, entri())
    penanda = perubahan(klien, "0")["penanda"]
    data = perubahan(klien, penanda)
    assert data == {"entri": [], "pengaturan": None, "penanda": penanda, "masih_ada": False}


def test_akun_baru_tanpa_data(klien):
    assert perubahan(klien, "0") == {"entri": [], "pengaturan": None, "penanda": "0", "masih_ada": False}


# 4. Entri terhapus ikut, tanpa isi
def test_entri_terhapus_ikut_tanpa_isi(klien):
    e = entri()
    kirim(klien, TOKEN_A, e)
    penanda = perubahan(klien, "0")["penanda"]
    kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-5), dihapus_pada=jam(-5)))
    data = perubahan(klien, penanda)
    assert len(data["entri"]) == 1
    terhapus = data["entri"][0]
    assert terhapus["id"] == e["id"] and terhapus["dihapus_pada"] is not None
    assert terhapus["tanggal"] is None and terhapus["nama_makanan"] is None
    assert terhapus["karbohidrat_g"] is None and terhapus["sumber"] is None
    # Dari awal: entri itu muncul satu kali saja, dalam keadaan terhapus
    semua = perubahan(klien, "0")["entri"]
    assert len(semua) == 1 and semua[0]["dihapus_pada"] is not None


# 5. Pengaturan hanya muncul bila berubah
def test_pengaturan_hanya_muncul_bila_berubah(klien):
    atur(klien, 130, jam(-10))
    data = perubahan(klien, "0")
    assert data["pengaturan"]["nilai_batas_g"] == 130
    assert data["penanda"] == "1"
    kirim(klien, TOKEN_A, entri())
    data = perubahan(klien, "1")
    assert data["pengaturan"] is None
    assert len(data["entri"]) == 1


def test_pengaturan_ikut_dihitung_dalam_batas(klien):
    atur(klien, 130, jam(-10))
    kirim(klien, TOKEN_A, entri(), entri())
    data = perubahan(klien, "0", batas=1)
    assert data["pengaturan"] is not None and data["entri"] == []
    assert data["masih_ada"] is True


# 6. Kiriman yang tidak mengubah apa pun tidak menaikkan nomor urut
def test_kiriman_ulang_tidak_menaikkan_nomor(klien):
    e = entri(diubah=jam(-30))
    kirim(klien, TOKEN_A, e)
    kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-90)))  # kiriman ulang (K-23)
    kirim(klien, TOKEN_A, e)
    assert perubahan(klien, "0")["penanda"] == "1"


def test_penghapusan_ulang_tidak_menaikkan_nomor(klien):
    e = entri()
    hapus = dict(e, diubah_pada=jam(-5), dihapus_pada=jam(-5))
    kirim(klien, TOKEN_A, e)
    kirim(klien, TOKEN_A, hapus)
    kirim(klien, TOKEN_A, hapus)
    assert perubahan(klien, "0")["penanda"] == "2"


def test_pengaturan_lama_tidak_menaikkan_nomor(klien):
    atur(klien, 130, jam(-10))
    assert atur(klien, 100, jam(-60)) == {"status": "diabaikan"}
    assert perubahan(klien, "0")["penanda"] == "1"


def test_penghapusan_menaikkan_nomor(klien):
    e = entri(diubah=jam(-90))
    kirim(klien, TOKEN_A, e)
    kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-30), dihapus_pada=jam(-30)))
    data = perubahan(klien, "1")
    assert data["penanda"] == "2" and data["entri"][0]["dihapus_pada"] is not None


# 7. Akun A tidak melihat perubahan akun B
def test_akun_a_tidak_melihat_perubahan_akun_b(klien):
    kirim(klien, TOKEN_B, entri(nama="Rahasia B"))
    atur(klien, 90, jam(-5), token=TOKEN_B)
    assert perubahan(klien, "0", token=TOKEN_A) == {
        "entri": [], "pengaturan": None, "penanda": "0", "masih_ada": False}
    # Nomor urut terpisah per akun
    kirim(klien, TOKEN_A, entri())
    assert perubahan(klien, "0", token=TOKEN_A)["penanda"] == "1"
    assert perubahan(klien, "0", token=TOKEN_B)["penanda"] == "2"


# 8. sejak terlalu besar: 409
def test_sejak_terlalu_besar_409(klien):
    kirim(klien, TOKEN_A, entri())
    data = perubahan(klien, "99", status=409)
    assert data == {"kode": "penanda_tidak_dikenal"}


def test_sejak_untuk_akun_baru_409(klien):
    assert perubahan(klien, "1", status=409) == {"kode": "penanda_tidak_dikenal"}


# 9. sejak dan batas tidak sah: 422
@pytest.mark.parametrize("sejak", ["abc", "-1", "1.5", " 1", "1" * 21])
def test_sejak_tidak_sah_422(klien, sejak):
    perubahan(klien, sejak, status=422)


@pytest.mark.parametrize("batas", [0, -1, 501, "abc"])
def test_batas_tidak_sah_422(klien, batas):
    perubahan(klien, "0", batas=batas, status=422)


def test_batas_maksimal_500_boleh(klien):
    perubahan(klien, "0", batas=500)


# 10. Token tidak sah: 401
@pytest.mark.parametrize("headers", [{}, kepala("token-asal-asalan-yang-tidak-dikenal"),
                                     {"Authorization": f"Basic {TOKEN_A}"}])
def test_token_tidak_sah_401(klien, headers):
    r = klien.get("/sync/perubahan", params={"sejak": "0"}, headers=headers)
    assert r.status_code == 401


# /sync/pulihkan dipertahankan sementara: hasilnya sama dengan cek perubahan dari 0
def test_pulihkan_sama_dengan_perubahan_dari_nol(klien):
    e = entri()
    kirim(klien, TOKEN_A, e, entri())
    kirim(klien, TOKEN_A, dict(e, diubah_pada=jam(-5), dihapus_pada=jam(-5)))
    atur(klien, 130, jam(-1))
    r = klien.get("/sync/pulihkan", headers=kepala(TOKEN_A)).json()
    d = perubahan(klien, "0")
    assert r["entri"] == d["entri"] and r["pengaturan"] == d["pengaturan"]
