"""PenyimpananServer untuk spike sinkronisasi (versi SQLite).

Semua akses database ada di modul ini. Endpoint di main.py hanya memanggil tiga fungsi:
simpan_entri, simpan_pengaturan, dan pulihkan. Untuk pindah ke database lain (misalnya
PostgreSQL di Azure), cukup buat kelas baru dengan tiga fungsi yang sama.

Aturan yang dijaga di sini:
- Data selalu disimpan per akun (sub Google). Akun hanya bisa membaca datanya sendiri.
- Entri yang sama (sub, id) ditimpa hanya bila versi yang masuk lebih baru.
- Penghapusan disimpan sebagai tombstone dan bersifat final: entri yang sudah dihapus
  tidak bisa "hidup" lagi, walaupun ada kiriman versi tidak terhapus dengan jam yang lebih baru.
- Isi entri yang dihapus (nama makanan, karbohidrat, sumber) dibuang dari server.
  Yang tersisa hanya id, tanggal, dan waktu hapus, cukup untuk menyembunyikannya di HP.
- Semua perintah SQL memakai parameter (?), bukan teks yang disambung, untuk mencegah SQL injection.
"""
import sqlite3
from contextlib import closing

from model import EntriIn, PengaturanIn, ke_utc_teks

SKEMA = """
CREATE TABLE IF NOT EXISTS entri (
    sub           TEXT NOT NULL,
    id            TEXT NOT NULL,
    tanggal       TEXT NOT NULL,
    nama_makanan  TEXT,
    karbohidrat_g REAL,
    sumber        TEXT,
    diubah_pada   TEXT NOT NULL,
    dihapus_pada  TEXT,
    PRIMARY KEY (sub, id)
);
CREATE TABLE IF NOT EXISTS pengaturan (
    sub           TEXT PRIMARY KEY,
    jenis_batas   TEXT NOT NULL,
    nilai_batas_g REAL NOT NULL,
    diubah_pada   TEXT NOT NULL
);
"""

# Timpa hanya bila entri di server belum terhapus, dan yang masuk adalah penghapusan
# atau versi yang lebih baru.
SQL_SIMPAN_ENTRI = """
INSERT INTO entri (sub, id, tanggal, nama_makanan, karbohidrat_g, sumber, diubah_pada, dihapus_pada)
VALUES (?, ?, ?, ?, ?, ?, ?, ?)
ON CONFLICT (sub, id) DO UPDATE SET
    tanggal       = excluded.tanggal,
    nama_makanan  = excluded.nama_makanan,
    karbohidrat_g = excluded.karbohidrat_g,
    sumber        = excluded.sumber,
    diubah_pada   = excluded.diubah_pada,
    dihapus_pada  = excluded.dihapus_pada
WHERE entri.dihapus_pada IS NULL
  AND (excluded.dihapus_pada IS NOT NULL OR excluded.diubah_pada > entri.diubah_pada)
"""

SQL_SIMPAN_PENGATURAN = """
INSERT INTO pengaturan (sub, jenis_batas, nilai_batas_g, diubah_pada)
VALUES (?, ?, ?, ?)
ON CONFLICT (sub) DO UPDATE SET
    jenis_batas   = excluded.jenis_batas,
    nilai_batas_g = excluded.nilai_batas_g,
    diubah_pada   = excluded.diubah_pada
WHERE excluded.diubah_pada > pengaturan.diubah_pada
"""


class PenyimpananSQLite:
    def __init__(self, lokasi: str):
        self.lokasi = lokasi
        with closing(self._buka()) as conn:
            conn.executescript(SKEMA)

    def _buka(self) -> sqlite3.Connection:
        conn = sqlite3.connect(self.lokasi)
        conn.row_factory = sqlite3.Row
        return conn

    def simpan_entri(self, sub: str, daftar: list[EntriIn]) -> dict:
        diterima, diabaikan = [], []
        with closing(self._buka()) as conn, conn:
            for e in daftar:
                id_ = str(e.id)
                diubah = ke_utc_teks(e.diubah_pada)
                if e.dihapus_pada is None:
                    isi = (e.nama_makanan, e.karbohidrat_g, e.sumber)
                    dihapus = None
                else:
                    isi = (None, None, None)  # isi entri terhapus tidak disimpan
                    dihapus = ke_utc_teks(e.dihapus_pada)
                cur = conn.execute(
                    SQL_SIMPAN_ENTRI,
                    (sub, id_, e.tanggal.isoformat(), *isi, diubah, dihapus),
                )
                if cur.rowcount == 1:
                    diterima.append(id_)
                    continue
                # Tidak ditimpa. Dua keadaan tetap dihitung diterima, supaya aplikasi
                # menandainya sudah tercadangkan:
                # - kiriman ulang versi yang sama (idempoten)
                # - penghapusan untuk entri yang di server memang sudah terhapus
                ada = conn.execute(
                    "SELECT diubah_pada, dihapus_pada FROM entri WHERE sub = ? AND id = ?",
                    (sub, id_),
                ).fetchone()
                sama = ada["diubah_pada"] == diubah and ada["dihapus_pada"] == dihapus
                sudah_terhapus = dihapus is not None and ada["dihapus_pada"] is not None
                if sama or sudah_terhapus:
                    diterima.append(id_)
                else:
                    diabaikan.append(id_)
        return {"diterima": diterima, "diabaikan": diabaikan}

    def simpan_pengaturan(self, sub: str, p: PengaturanIn) -> dict:
        diubah = ke_utc_teks(p.diubah_pada)
        with closing(self._buka()) as conn, conn:
            cur = conn.execute(
                SQL_SIMPAN_PENGATURAN, (sub, p.jenis_batas, p.nilai_batas_g, diubah)
            )
            if cur.rowcount == 1:
                return {"status": "diterima"}
            ada = conn.execute(
                "SELECT jenis_batas, nilai_batas_g, diubah_pada FROM pengaturan WHERE sub = ?",
                (sub,),
            ).fetchone()
        sama = (ada["diubah_pada"], ada["jenis_batas"], ada["nilai_batas_g"]) == (
            diubah, p.jenis_batas, p.nilai_batas_g)
        return {"status": "diterima" if sama else "diabaikan"}

    def pulihkan(self, sub: str) -> dict:
        with closing(self._buka()) as conn:
            baris_entri = conn.execute(
                "SELECT id, tanggal, nama_makanan, karbohidrat_g, sumber, diubah_pada, dihapus_pada "
                "FROM entri WHERE sub = ? ORDER BY tanggal DESC, diubah_pada DESC",
                (sub,),
            ).fetchall()
            baris_atur = conn.execute(
                "SELECT jenis_batas, nilai_batas_g, diubah_pada FROM pengaturan WHERE sub = ?",
                (sub,),
            ).fetchone()
        return {
            "entri": [dict(b) for b in baris_entri],
            "pengaturan": dict(baris_atur) if baris_atur else None,
        }
