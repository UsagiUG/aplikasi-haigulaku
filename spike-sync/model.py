"""Bentuk data yang boleh dikirim aplikasi ke server sinkronisasi.

Semua validasi isian ada di sini: data yang tidak sesuai ditolak FastAPI dengan 422
sebelum sampai ke database.
"""
from datetime import date, datetime, timedelta, timezone
from typing import Literal, Optional
from uuid import UUID

from pydantic import AwareDatetime, BaseModel, ConfigDict, Field, field_validator

MAKS_ENTRI_PER_PERMINTAAN = 500
# Waktu dari HP boleh sedikit di depan jam server (jam HP tidak pernah persis sama),
# tetapi tidak jauh. Tanpa batas ini, satu kiriman bertanggal 2099 akan "menang" selamanya
# dan semua perubahan yang benar sesudahnya diabaikan.
MAKS_LEBIH_CEPAT = timedelta(minutes=5)
Sumber = Literal["barcode", "ocr", "menu", "manual"]


def ke_utc_teks(waktu: datetime) -> str:
    """Ubah waktu ke teks UTC dengan format tetap, supaya bisa dibandingkan sebagai teks."""
    return waktu.astimezone(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%fZ")


def tidak_di_masa_depan(waktu: Optional[datetime]) -> Optional[datetime]:
    if waktu is not None and waktu > datetime.now(timezone.utc) + MAKS_LEBIH_CEPAT:
        raise ValueError("waktu lebih dari 5 menit di depan jam server; periksa jam perangkat")
    return waktu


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

    @field_validator("nama_makanan")
    @classmethod
    def rapikan_nama(cls, v: Optional[str]) -> Optional[str]:
        if v is None:
            return None
        v = v.strip()
        return v or None

    @field_validator("diubah_pada", "dihapus_pada")
    @classmethod
    def cek_jam(cls, v):
        return tidak_di_masa_depan(v)


class KirimEntriIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    entri: list[EntriIn] = Field(min_length=1, max_length=MAKS_ENTRI_PER_PERMINTAAN)


class PengaturanIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    jenis_batas: Literal["standar", "kustom"]
    nilai_batas_g: float = Field(gt=0, le=1000)
    diubah_pada: AwareDatetime

    @field_validator("diubah_pada")
    @classmethod
    def cek_jam(cls, v):
        return tidak_di_masa_depan(v)
