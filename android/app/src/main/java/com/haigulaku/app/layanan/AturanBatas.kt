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

    /**
     * Angka gram paling besar untuk entri (K-27) dan batas asupan kustom (K-26).
     * Harus sama dengan aturan keamanan di android/firestore.rules: tulisan yang ditolak
     * Firestore dibatalkan di HP tanpa pesan (K-25).
     */
    const val MAKS_GRAM = 1000.0

    /** Panjang nama makanan paling banyak (K-26), sama dengan aturan keamanan Firestore. */
    const val MAKS_NAMA = 100

    /** Karbohidrat satu entri: 0 sampai [MAKS_GRAM] (K-27). Produk 0 g boleh dicatat. */
    fun gramEntriSah(g: Double): Boolean = !g.isNaN() && g >= 0.0 && g <= MAKS_GRAM

    /** Batas asupan kustom: lebih dari 0 sampai [MAKS_GRAM] (bagian 4 spec, K-26). */
    fun gramBatasSah(g: Double): Boolean = !g.isNaN() && g > 0.0 && g <= MAKS_GRAM

    /**
     * Membaca karbohidrat entri dari teks yang diketik pengguna. Menerima koma atau titik desimal.
     * Null bila bukan angka atau di luar 0 sampai [MAKS_GRAM] (K-27).
     */
    fun bacaGramEntri(teks: String): Double? = bacaAngka(teks)?.takeIf { gramEntriSah(it) }

    /** Membaca batas asupan kustom. Null bila bukan angka atau di luar lebih dari 0 sampai [MAKS_GRAM]. */
    fun bacaGramBatas(teks: String): Double? = bacaAngka(teks)?.takeIf { gramBatasSah(it) }

    private fun bacaAngka(teks: String): Double? = teks.trim().replace(',', '.').toDoubleOrNull()

    /** Nama makanan yang disimpan: tanpa spasi di tepi, null bila kosong, paling banyak [MAKS_NAMA] huruf. */
    fun rapikanNama(nama: String?): String? = nama?.trim()?.takeIf { it.isNotEmpty() }?.take(MAKS_NAMA)?.trimEnd()

    /** Format angka gram untuk ditampilkan: tanpa desimal bila bulat, selain itu satu desimal. */
    fun formatGram(g: Double): String {
        val bulat = Math.round(g * 10) / 10.0
        return if (bulat % 1.0 == 0.0) bulat.toLong().toString()
        else bulat.toString().replace('.', ',')
    }
}
