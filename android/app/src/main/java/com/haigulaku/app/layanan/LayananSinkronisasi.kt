package com.haigulaku.app.layanan

/**
 * Antarmuka sinkronisasi (K-04, K-19, K-20, K-21).
 *
 * Belum dibuat sungguhan: menunggu hasil spike-sync bagian B.
 * LayananAsupan sudah memanggil [kirimPerubahan] setiap ada entri baru,
 * penghapusan, atau perubahan batas, tanpa menunggu hasilnya.
 */
interface LayananSinkronisasi {
    /** Kirim perubahan yang belum terkirim (tersinkron = false). Tidak boleh melempar error ke pemanggil. */
    fun kirimPerubahan()

    /** Kirim antrean, lalu tarik dan terapkan perubahan dari server (K-20). Dipanggil setelah login dan saat aplikasi dibuka. */
    fun periksaPerubahan()
}

/** Pengganti sementara: tidak melakukan apa-apa. Data tetap aman di penyimpanan lokal. */
class SinkronisasiBelumAktif : LayananSinkronisasi {
    override fun kirimPerubahan() {}
    override fun periksaPerubahan() {}
}
