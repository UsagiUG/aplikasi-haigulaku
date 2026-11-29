package com.haigulaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Sumber input sebuah entri (bagian 3 spec). */
enum class SumberInput(val label: String) {
    BARCODE("Barcode"),
    OCR("Label gizi"),
    MENU("Menu"),
    MANUAL("Manual"),
}

/**
 * Satu entri asupan karbohidrat.
 *
 * Penanda sinkronisasi (K-10):
 * - [diubahPada]: waktu terakhir entri diubah (epoch milidetik, UTC).
 * - [dihapusPada]: terisi bila entri dihapus. Entri tidak benar-benar dibuang,
 *   supaya penghapusan bisa dikirim ke server dan tidak muncul kembali.
 * - [tersinkron]: false bila ada perubahan yang belum terkirim ke server.
 */
@Entity(tableName = "catatan_asupan")
data class CatatanAsupan(
    @PrimaryKey val id: String,
    /** Tanggal lokal, format ISO (yyyy-MM-dd). */
    val tanggal: String,
    val namaMakanan: String?,
    val karbohidratG: Double,
    val sumber: SumberInput,
    val dibuatPada: Long,
    val diubahPada: Long,
    val dihapusPada: Long? = null,
    val tersinkron: Boolean = false,
)
