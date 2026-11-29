package com.haigulaku.app.data

/**
 * Data gizi dari OFF atau hasil OCR (bagian 3 spec). Hanya ditampilkan untuk dikonfirmasi,
 * tidak disimpan; nilainya disalin ke CatatanAsupan.
 */
data class DataGiziSementara(
    val namaProduk: String?,
    /** Karbohidrat total per sajian (gram). */
    val karbohidratG: Double,
    /** Mis. "30 g" atau "200 ml"; null bila tidak terbaca. */
    val ukuranPorsi: String?,
    val sajianPerKemasan: Double? = null,
    /** True bila label menulis "< x g". */
    val kurangDari: Boolean = false,
)
