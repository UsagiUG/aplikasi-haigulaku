package com.haigulaku.app.data

/** Jenis batas asupan harian. [kode] = nilai field jenis_batas di Firestore. */
enum class JenisBatas(val kode: String) {
    STANDAR("standar"),
    KUSTOM("kustom");

    companion object {
        fun dariKode(kode: String?): JenisBatas? = entries.firstOrNull { it.kode == kode }
    }
}

/** Pengaturan batas harian. Satu dokumen per akun: pengguna/{uid}/pengaturan/batas (K-25). */
data class Pengaturan(
    val jenisBatas: JenisBatas = JenisBatas.STANDAR,
    /** Nilai batas kustom. Dipakai hanya bila [jenisBatas] = KUSTOM, selain itu null. */
    val nilaiKustomG: Double? = null,
)
