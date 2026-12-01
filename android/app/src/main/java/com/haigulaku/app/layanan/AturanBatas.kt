package com.haigulaku.app.layanan

import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan

/**
 * Aturan murni (tanpa Android) supaya mudah diuji dengan unit test.
 */
object AturanBatas {

    /**
     * Nilai batas standar SEMENTARA. Spec bagian 4: nilai standar ditentukan dari
     * sumber resmi saat penulisan laporan. Ganti angka ini setelah sumbernya dipilih.
     */
    const val BATAS_STANDAR_G = 130.0

    fun nilaiBatas(p: Pengaturan?): Double =
        if (p != null && p.jenisBatas == JenisBatas.KUSTOM && p.nilaiKustomG != null) p.nilaiKustomG
        else BATAS_STANDAR_G

    fun melebihi(total: Double, batas: Double): Boolean = total > batas

    /** Angka gram paling besar untuk entri dan batas asupan. Sama dengan batas server sinkronisasi (le=1000). */
    const val MAKS_GRAM = 1000.0

    /**
     * Membaca angka gram dari teks yang diketik pengguna. Menerima koma atau titik desimal.
     * Mengembalikan null bila bukan angka, tidak lebih dari 0, atau lebih dari [MAKS_GRAM].
     */
    fun bacaGram(teks: String): Double? {
        val angka = teks.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (angka.isNaN() || angka <= 0.0 || angka > MAKS_GRAM) return null
        return angka
    }

    /** Format angka gram untuk ditampilkan: tanpa desimal bila bulat, selain itu satu desimal. */
    fun formatGram(g: Double): String {
        val bulat = Math.round(g * 10) / 10.0
        return if (bulat % 1.0 == 0.0) bulat.toLong().toString()
        else bulat.toString().replace('.', ',')
    }
}
