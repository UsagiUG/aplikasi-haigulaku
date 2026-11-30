"""Bentuk data yang boleh dikirim aplikasi ke server sinkronisasi, dan koreksi jam HP (K-23).

Semua validasi isian ada di sini: data yang tidak sesuai ditolak FastAPI dengan 422
sebelum sampai ke database. Server tidak menolak kiriman karena jam HP; jam HP dikoreksi
dengan metode Airship (lihat koreksi_waktu).
"""
from datetime import date, datetime, timedelta, timezone
from typing import Literal, Optional
from uuid import UUID

from pydantic import AwareDatetime, BaseModel, ConfigDict, Field, field_validator

MAKS_ENTRI_PER_PERMINTAAN = 500
# tanggal entri hanya dihitung ulang dari waktu terkoreksi bila koreksinya lebih dari ini.
# Koreksi kecil hanyalah jeda jaringan; tanpa batas ini, entri yang dicatat menjelang tengah
# malam bisa pindah ke hari berikutnya hanya karena kiriman lambat.
AMBANG_KOREKSI_TANGGAL = timedelta(minutes=5)
Sumber = Literal["barcode", "ocr", "menu", "manual"]


def ke_utc_teks(waktu: datetime) -> str:
    """Ubah waktu ke teks UTC dengan format tetap, supaya bisa dibandingkan sebagai teks."""
    return waktu.astimezone(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%fZ")


def koreksi_waktu(waktu_hp: datetime, dikirim_pada: datetime, jam_server: datetime) -> datetime:
    """Metode Airship (K-23): waktu terkoreksi = jam server saat menerima - (dikirim_pada - waktu_hp).

    Selisih kirim dan kejadian diukur dengan jam HP yang sama, sehingga salah jam HP saling
    meniadakan. Hasilnya tidak boleh melewati jam server (terjadi bila dikirim_pada lebih awal
    dari waktu kejadian, misalnya jam HP dimundurkan di antara keduanya).
    """
    return min(jam_server - (dikirim_pada - waktu_hp), jam_server)


def ke_zona(teks: str) -> timezone:
    """'+07:00' -> timezone. Teks sudah dicek polanya oleh EntriIn."""
    tanda = -1 if teks[0] == "-" else 1
    return timezone(tanda * timedelta(hours=int(teks[1:3]), minutes=int(teks[4:6])))


class EntriIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    id: UUID
    tanggal: date
    # Software requirements: "nama makanan (boleh kosong)". Teks kosong disimpan sebagai null.
    nama_makanan: Optional[str] = Field(default=None, max_length=100)
    karbohidrat_g: float = Field(ge=0, le=1000)
    sumber: Sumber
    diubah_pada: AwareDatetime
    dihapus_pada: Optional[AwareDatetime] = None
    # Jam HP saat mengirim, untuk koreksi waktu (K-23).
    dikirim_pada: AwareDatetime
    # Zona waktu HP saat entri dicatat, mis. "+07:00", untuk menghitung tanggal (K-23).
    zona_waktu: str = Field(pattern=r"^[+-]\d{2}:\d{2}$")

    @field_validator("nama_makanan")
    @classmethod
    def rapikan_nama(cls, v: Optional[str]) -> Optional[str]:
        if v is None:
            return None
        v = v.strip()
        return v or None

    @field_validator("zona_waktu")
    @classmethod
    def cek_zona(cls, v: str) -> str:
        # Zona waktu di dunia berada antara -12:00 dan +14:00.
        if int(v[4:6]) >= 60 or abs(ke_zona(v).utcoffset(None)) > timedelta(hours=14):
            raise ValueError("zona waktu tidak sah")
        return v


class KirimEntriIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    entri: list[EntriIn] = Field(min_length=1, max_length=MAKS_ENTRI_PER_PERMINTAAN)


class PengaturanIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    jenis_batas: Literal["standar", "kustom"]
    nilai_batas_g: float = Field(gt=0, le=1000)
    diubah_pada: AwareDatetime
    # Jam HP saat mengirim, untuk koreksi waktu (K-23).
    dikirim_pada: AwareDatetime
