package com.haigulaku.app.data

/** Menu lokal (bagian 3 spec): hanya dibaca, nilainya perkiraan. */
data class Menu(
    val id: String,
    val nama: String,
    /** Karbohidrat untuk satu [ukuranPorsi]. */
    val karbohidratG: Double,
    val ukuranPorsi: String,
    val keterangan: String,
)
