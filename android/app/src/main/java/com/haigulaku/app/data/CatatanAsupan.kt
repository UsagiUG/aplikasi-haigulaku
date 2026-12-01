package com.haigulaku.app.data

/** Sumber input sebuah entri (bagian 3 spec). [kode] = nilai field sumber di Firestore. */
enum class SumberInput(val label: String, val kode: String) {
    BARCODE("Barcode", "barcode"),
    OCR("Label gizi", "ocr"),
    MENU("Menu", "menu"),
    MANUAL("Manual", "manual");

    companion object {
        fun dariKode(kode: String?): SumberInput? = entries.firstOrNull { it.kode == kode }
    }
}

/**
 * Satu entri asupan karbohidrat. Disimpan sebagai satu dokumen Firestore
 * pengguna/{uid}/entri/{id} (K-25). Entri tidak bisa diubah, hanya dibuat dan dihapus.
 */
data class CatatanAsupan(
    val id: String,
    /** Tanggal lokal, format ISO (yyyy-MM-dd). */
    val tanggal: String,
    val namaMakanan: String?,
    val karbohidratG: Double,
    val sumber: SumberInput,
    /** Waktu dicatat (epoch milidetik), untuk urutan di histori. */
    val dibuatPada: Long,
)
