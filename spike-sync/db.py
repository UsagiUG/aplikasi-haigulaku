"""PenyimpananServer untuk spike sinkronisasi (versi SQLite).

Semua akses database ada di modul ini. Endpoint di main.py hanya memanggil fungsi publik
kelas ini: simpan_entri, simpan_pengaturan, baca_perubahan_sejak, dan pulihkan. Untuk pindah
ke database lain (misalnya PostgreSQL di Azure), cukup buat kelas baru dengan fungsi yang sama.

Aturan yang dijaga di sini:
- Data selalu disimpan per akun (sub Google). Akun hanya bisa membaca datanya sendiri.
- Entri yang sama (sub, id) ditimpa hanya bila versi yang masuk lebih baru.
- Penghapusan disimpan sebagai tombstone dan bersifat final: entri yang sudah dihapus
  tidak bisa "hidup" lagi, walaupun ada kiriman versi tidak terhapus dengan jam yang lebih baru.
- Isi entri yang dihapus (nama makanan, karbohidrat, sumber) dibuang dari server.
- Nomor urut per akun (K-20): setiap entri atau pengaturan yang benar-benar berubah di server
  mendapat nomor urut akun berikutnya. Kenaikan nomor dan penulisan baris terjadi dalam satu
  transaksi yang mengunci penulisan (BEGIN IMMEDIATE), sehingga nomor tidak pernah tertukar
  urutan atau terlewat dibaca. Kiriman yang diabaikan tidak menaikkan nomor.
- Semua perintah SQL memakai parameter (?), bukan teks yang disambung, untuk mencegah SQL injection.
"""
import sqlite3
from contextlib import closing

from model import EntriIn, PengaturanIn, ke_utc_teks

SKEMA = """
CREATE TABLE IF NOT EXISTS akun (
    sub        TEXT PRIMARY KEY,
    nomor_urut INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS entri (
    sub           TEXT NOT NULL,
    id            TEXT NOT NULL,
    tanggal       TEXT NOT NULL,
    nama_makanan  TEXT,
    karbohidrat_g REAL,
    sumber        TEXT,
    diubah_pada   TEXT NOT NULL,
    dihapus_pada  TEXT,
    nomor         INTEGER NOT NULL,
    PRIMARY KEY (sub, id)
);
CREATE INDEX IF NOT EXISTS entri_per_nomor ON entri (sub, nomor);
CREATE TABLE IF NOT EXISTS pengaturan (
    sub           TEXT PRIMARY KEY,
    jenis_batas   TEXT NOT NULL,
    nilai_batas_g REAL NOT NULL,
    diubah_pada   TEXT NOT NULL,
    nomor         INTEGER NOT NULL
);
"""

# Timpa hanya bila entri di server belum terhapus, dan yang masuk adalah penghapusan
# atau versi yang lebih baru. Baris yang ditimpa mendapat nomor urut baru.
SQL_SIMPAN_ENTRI = """
INSERT INTO entri (sub, id, tanggal, nama_makanan, karbohidrat_g, sumber, diubah_pada, dihapus_pada, nomor)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
ON CONFLICT (sub, id) DO UPDATE SET
    tanggal       = excluded.tanggal,
    nama_makanan  = excluded.nama_makanan,
    karbohidrat_g = excluded.karbohidrat_g,
    sumber        = excluded.sumber,
    diubah_pada   = excluded.diubah_pada,
    dihapus_pada  = excluded.dihapus_pada,
    nomor         = excluded.nomor
WHERE entri.dihapus_pada IS NULL
  AND (excluded.dihapus_pada IS NOT NULL OR excluded.diubah_pada > entri.diubah_pada)
"""

SQL_SIMPAN_PENGATURAN = """
INSERT INTO pengaturan (sub, jenis_batas, nilai_batas_g, diubah_pada, nomor)
VALUES (?, ?, ?, ?, ?)
ON CONFLICT (sub) DO UPDATE SET
    jenis_batas   = excluded.jenis_batas,
    nilai_batas_g = excluded.nilai_batas_g,
    diubah_pada   = excluded.diubah_pada,
    nomor         = excluded.nomor
WHERE excluded.diubah_pada > pengaturan.diubah_pada
"""

# Satu daftar berurutan dari dua tabel: entri dan pengaturan yang berubah setelah penanda.
SQL_PERUBAHAN = """
SELECT 'entri' AS jenis, nomor, id, tanggal, nama_makanan, karbohidrat_g, sumber,
       diubah_pada, dihapus_pada, NULL AS jenis_batas, NULL AS nilai_batas_g
  FROM entri WHERE sub = ? AND nomor > ?
UNION ALL
SELECT 'pengaturan' AS jenis, nomor, NULL, NULL, NULL, NULL, NULL,
       diubah_pada, NULL, jenis_batas, nilai_batas_g
  FROM pengaturan WHERE sub = ? AND nomor > ?
ORDER BY nomor
LIMIT ?
"""


class PenandaTidakDikenal(Exception):
    """Penanda lebih besar dari nomor urut akun, misalnya karena database server pernah diganti."""


class PenyimpananSQLite:
    def __init__(self, lokasi: str):
        self.lokasi = lokasi
        with closing(self._buka()) as conn:
            self._migrasi(conn)
            conn.executescript(SKEMA)

    def _buka(self) -> sqlite3.Connection:
        # isolation_level=None: transaksi diatur sendiri dengan BEGIN IMMEDIATE / COMMIT.
        conn = sqlite3.connect(self.lokasi, timeout=10, isolation_level=None)
        conn.row_factory = sqlite3.Row
        return conn

    @staticmethod
    def _migrasi(conn: sqlite3.Connection) -> None:
        """Database dari versi spike sebelumnya belum punya kolom nomor. Karena ini masih spike,
        tabel lama dibuat ulang dari nol (belum ada data pengguna asli)."""
        kolom = {b["name"] for b in conn.execute("PRAGMA table_info(entri)")}
        if kolom and "nomor" not in kolom:
            conn.executescript("DROP TABLE IF EXISTS entri; DROP TABLE IF EXISTS pengaturan;")

    @staticmethod
    def _mulai_tulis(conn: sqlite3.Connection, sub: str) -> int:
        """Mulai transaksi tulis yang terkunci, lalu kembalikan nomor urut akun saat ini."""
        conn.execute("BEGIN IMMEDIATE")
        conn.execute("INSERT OR IGNORE INTO akun (sub, nomor_urut) VALUES (?, 0)", (sub,))
        return conn.execute("SELECT nomor_urut FROM akun WHERE sub = ?", (sub,)).fetchone()[0]

    @staticmethod
    def _selesai_tulis(conn: sqlite3.Connection, sub: str, nomor: int) -> None:
        conn.execute("UPDATE akun SET nomor_urut = ? WHERE sub = ?", (nomor, sub))
        conn.execute("COMMIT")

    def simpan_entri(self, sub: str, daftar: list[EntriIn]) -> dict:
        diterima, diabaikan = [], []
        with closing(self._buka()) as conn:
            nomor = self._mulai_tulis(conn, sub)
            try:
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
                        (sub, id_, e.tanggal.isoformat(), *isi, diubah, dihapus, nomor + 1),
                    )
                    if cur.rowcount == 1:
                        nomor += 1
                        diterima.append(id_)
                        continue
                    # Tidak ditimpa (nomor tidak naik). Dua keadaan tetap dihitung diterima,
                    # supaya aplikasi menandainya sudah tercadangkan:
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
                self._selesai_tulis(conn, sub, nomor)
            except BaseException:
                conn.execute("ROLLBACK")
                raise
        return {"diterima": diterima, "diabaikan": diabaikan}

    def simpan_pengaturan(self, sub: str, p: PengaturanIn) -> dict:
        diubah = ke_utc_teks(p.diubah_pada)
        with closing(self._buka()) as conn:
            nomor = self._mulai_tulis(conn, sub)
            try:
                cur = conn.execute(
                    SQL_SIMPAN_PENGATURAN,
                    (sub, p.jenis_batas, p.nilai_batas_g, diubah, nomor + 1),
                )
                if cur.rowcount == 1:
                    self._selesai_tulis(conn, sub, nomor + 1)
                    return {"status": "diterima"}
                ada = conn.execute(
                    "SELECT jenis_batas, nilai_batas_g, diubah_pada FROM pengaturan WHERE sub = ?",
                    (sub,),
                ).fetchone()
                conn.execute("COMMIT")
            except BaseException:
                conn.execute("ROLLBACK")
                raise
        sama = (ada["diubah_pada"], ada["jenis_batas"], ada["nilai_batas_g"]) == (
            diubah, p.jenis_batas, p.nilai_batas_g)
        return {"status": "diterima" if sama else "diabaikan"}

    def baca_perubahan_sejak(self, sub: str, sejak: int, batas: int) -> dict:
        """bacaPerubahanSejak(akun, penanda, batas) di K-20.

        Mengembalikan perubahan dengan nomor urut lebih dari `sejak`, urut naik, paling banyak
        `batas` baris (entri dan pengaturan dihitung bersama). Melempar PenandaTidakDikenal bila
        `sejak` lebih besar dari nomor urut akun.
        """
        with closing(self._buka()) as conn:
            akun = conn.execute("SELECT nomor_urut FROM akun WHERE sub = ?", (sub,)).fetchone()
            nomor_akun = akun["nomor_urut"] if akun else 0
            if sejak > nomor_akun:
                raise PenandaTidakDikenal()
            baris = conn.execute(SQL_PERUBAHAN, (sub, sejak, sub, sejak, batas + 1)).fetchall()

        masih_ada = len(baris) > batas
        baris = baris[:batas]
        entri, pengaturan = [], None
        for b in baris:
            if b["jenis"] == "pengaturan":
                pengaturan = {
                    "jenis_batas": b["jenis_batas"],
                    "nilai_batas_g": b["nilai_batas_g"],
                    "diubah_pada": b["diubah_pada"],
                }
            elif b["dihapus_pada"] is not None:
                # Entri terhapus: hanya id, diubah_pada, dihapus_pada (K-20)
                entri.append({
                    "id": b["id"], "tanggal": None, "nama_makanan": None, "karbohidrat_g": None,
                    "sumber": None, "diubah_pada": b["diubah_pada"], "dihapus_pada": b["dihapus_pada"],
                })
            else:
                entri.append({
                    "id": b["id"], "tanggal": b["tanggal"], "nama_makanan": b["nama_makanan"],
                    "karbohidrat_g": b["karbohidrat_g"], "sumber": b["sumber"],
                    "diubah_pada": b["diubah_pada"], "dihapus_pada": None,
                })
        penanda = baris[-1]["nomor"] if baris else sejak
        return {"entri": entri, "pengaturan": pengaturan, "penanda": str(penanda), "masih_ada": masih_ada}

    def pulihkan(self, sub: str) -> dict:
        """Semua data akun: sama dengan membaca perubahan dari 0 sampai masih_ada false."""
        semua, pengaturan, sejak = [], None, 0
        while True:
            hal = self.baca_perubahan_sejak(sub, sejak, 500)
            semua.extend(hal["entri"])
            pengaturan = hal["pengaturan"] or pengaturan
            sejak = int(hal["penanda"])
            if not hal["masih_ada"]:
                return {"entri": semua, "pengaturan": pengaturan}
