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
 * - [zonaWaktu]: zona waktu HP saat entri dicatat (mis. "+07:00"), dikirim ke server supaya
 *   server bisa menghitung [tanggal] dari waktu terkoreksi (K-23). Null untuk entri yang dicatat
 *   sebelum versi database 3, dan untuk entri dari HP lain (tidak pernah dikirim dari HP ini).
 * - [ditolakServer]: true bila server menolak isinya (422, mis. lebih dari 1000 g). Entri tetap
 *   tersimpan dan terhitung di HP ini, tetapi tidak dikirim ulang, dan dashboard memberi tahu pengguna.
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
    val zonaWaktu: String? = null,
    val ditolakServer: Boolean = false,
)
