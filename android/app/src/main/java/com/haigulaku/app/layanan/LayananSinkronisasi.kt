package com.haigulaku.app.layanan

import android.util.Log
import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.PenyimpananLokal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Sinkronisasi dua arah (K-04, K-19, K-20, K-21, K-23).
 *
 * Pemanggil tidak menunggu dan tidak pernah menerima error: kegagalan tidak ditampilkan
 * ke pengguna dan dicoba lagi pada pemicu berikutnya (bagian 4 spec).
 */
interface LayananSinkronisasi {
    /** Kirim antrean perubahan yang belum terkirim (tersinkron = false). Dipanggil LayananAsupan setiap ada perubahan. */
    fun kirimPerubahan()

    /**
     * Cek berkala (K-20): kirim antrean dulu, lalu tarik dan terapkan perubahan dari server.
     * Dipanggil setelah login ([dariAwal] = true, inilah Pulihkan Data) dan setiap kali aplikasi
     * dibuka atau kembali ke depan (K-21).
     */
    fun periksaPerubahan(dariAwal: Boolean = false)
}

/** Dipakai bila alamat server sinkronisasi belum diatur. Data tetap aman di penyimpanan lokal. */
class SinkronisasiBelumAktif : LayananSinkronisasi {
    override fun kirimPerubahan() {}
    override fun periksaPerubahan(dariAwal: Boolean) {}
}

/** Akun yang sedang login beserta token untuk server. */
data class Sesi(val sub: String, val token: String)

class SinkronisasiServer(
    private val penyimpanan: PenyimpananLokal,
    private val klien: KlienSinkronisasi,
    /** Null bila belum login atau token tidak bisa didapat (mis. tidak ada internet). */
    private val ambilSesi: suspend () -> Sesi?,
    private val cakupan: CoroutineScope,
    /** Catatan untuk Logcat. Tidak pernah berisi token atau isi entri. */
    private val catat: (String) -> Unit = { Log.w("Sinkronisasi", it) },
) : LayananSinkronisasi {

    private enum class Tugas { KIRIM, PERIKSA, DARI_AWAL }

    // Hanya satu proses berjalan pada satu waktu (K-20).
    private val sibuk = AtomicBoolean(false)
    // Pemicu yang datang saat proses berjalan. Cek berkala biasa diabaikan (K-20); tetapi
    // pengiriman entri baru dan pemulihan setelah login dijalankan setelah proses selesai,
    // supaya entri yang baru dicatat tidak menunggu sampai aplikasi dibuka lagi.
    private val kirimTertunda = AtomicBoolean(false)
    private val dariAwalTertunda = AtomicBoolean(false)
    // True bila server membalas "diabaikan" pada pengiriman terakhir (K-23). Hanya diubah oleh
    // proses yang sedang berjalan, dan hanya satu proses berjalan pada satu waktu.
    private var adaDiabaikan = false

    override fun kirimPerubahan() = picu(Tugas.KIRIM)

    override fun periksaPerubahan(dariAwal: Boolean) = picu(if (dariAwal) Tugas.DARI_AWAL else Tugas.PERIKSA)

    private fun picu(tugas: Tugas) {
        if (!sibuk.compareAndSet(false, true)) {
            when (tugas) {
                Tugas.KIRIM -> kirimTertunda.set(true)
                Tugas.DARI_AWAL -> dariAwalTertunda.set(true)
                Tugas.PERIKSA -> {}
            }
            return
        }
        cakupan.launch {
            try {
                var berikut: Tugas? = tugas
                while (berikut != null) {
                    jalankan(berikut)
                    berikut = tugasTertunda()
                }
            } finally {
                sibuk.set(false)
            }
            // Pemicu yang masuk tepat saat proses selesai.
            tugasTertunda()?.let { picu(it) }
        }
    }

    private fun tugasTertunda(): Tugas? = when {
        dariAwalTertunda.getAndSet(false) -> Tugas.DARI_AWAL
        kirimTertunda.getAndSet(false) -> Tugas.KIRIM
        else -> null
    }

    private suspend fun jalankan(tugas: Tugas) {
        try {
            if (tugas == Tugas.KIRIM) kirimLaluTarikBilaDiabaikan()
            else periksaSekarang(dariAwal = tugas == Tugas.DARI_AWAL)
        } catch (e: Exception) {
            // Tidak boleh mengganggu pengguna; dicoba lagi pada pemicu berikutnya.
            catat("gagal: ${e.javaClass.simpleName}")
        }
    }

    /** Satu cek berkala lengkap. True bila antrean terkirim dan semua halaman diterapkan. */
    suspend fun periksaSekarang(dariAwal: Boolean = false): Boolean {
        val sesi = ambilSesi() ?: return false
        if (!kirimAntrean(sesi)) return false
        return tarikPerubahan(sesi, dariAwal)
    }

    /** Kirim antrean offline. True bila semua yang bisa dikirim sudah terkirim. */
    suspend fun kirimAntrean(): Boolean = ambilSesi()?.let { kirimAntrean(it) } ?: false

    /**
     * Pemicu kirim (entri baru, hapus, atur batas). Bila server mengabaikan sesuatu, perubahan
     * langsung ditarik ulang dari awal, supaya HP ini segera memakai versi server (K-23).
     */
    suspend fun kirimLaluTarikBilaDiabaikan(): Boolean {
        val sesi = ambilSesi() ?: return false
        if (!kirimAntrean(sesi)) return false
        return if (adaDiabaikan) tarikPerubahan(sesi, dariAwal = false) else true
    }

    /**
     * Mengirim antrean. Bila server membalas "diabaikan" (server punya versi yang lebih baru),
     * penanda diubah ke "0" (K-23), sehingga penarikan berikutnya mulai dari awal. Versi pemenang
     * di server bisa bernomor urut lebih kecil dari penanda HP ini, jadi tidak akan datang bila
     * penarikan dilanjutkan dari penanda.
     */
    private suspend fun kirimAntrean(sesi: Sesi): Boolean {
        adaDiabaikan = false
        for (bagian in penyimpanan.entriBelumTersinkron().chunked(UKURAN_KIRIM)) {
            when (val h = klien.kirimEntri(sesi.token, bagian)) {
                is HasilKirim.Diterima -> tandaiTerkirim(sesi, bagian, h)
                // Satu entri yang tidak sah membuat seluruh kiriman ditolak (422). Kirim satu per satu
                // supaya entri lain tetap terkirim. Entri yang ditolak ditandai, supaya tidak dikirim
                // ulang terus (isinya akan tetap ditolak), dan dashboard memberi tahu pengguna.
                HasilKirim.Ditolak -> for (e in bagian) {
                    when (val h1 = klien.kirimEntri(sesi.token, listOf(e))) {
                        is HasilKirim.Diterima -> tandaiTerkirim(sesi, listOf(e), h1)
                        HasilKirim.Ditolak -> {
                            penyimpanan.tandaiDitolakServer(e.id, e.diubahPada)
                            catat("entri ditolak server, tidak dikirim ulang")
                        }
                        HasilKirim.Gagal -> return false
                    }
                }
                HasilKirim.Gagal -> return false
            }
        }
        val p = penyimpanan.pengaturanSekarang()
        if (p != null && !p.tersinkron) {
            when (val h = klien.kirimPengaturan(sesi.token, p)) {
                is HasilKirim.Diterima -> {
                    penyimpanan.tandaiPengaturanTersinkron(p.diubahPada)
                    if (h.pengaturanDiabaikan) tarikUlangDariAwal(sesi)
                }
                HasilKirim.Ditolak -> catat("batas ditolak server, tetap di antrean")
                HasilKirim.Gagal -> return false
            }
        }
        return true
    }

    /**
     * "Diabaikan" berarti server sudah punya versi yang lebih baru. Entri yang diterima maupun
     * diabaikan ditandai terkirim supaya tidak dikirim berulang; versi server diambil dengan menarik ulang dari awal (K-23).
     * Sejak K-23 server tidak pernah mengabaikan entri, tetapi aplikasi tetap menanganinya.
     */
    private suspend fun tandaiTerkirim(sesi: Sesi, bagian: List<CatatanAsupan>, h: HasilKirim.Diterima) {
        for (e in bagian) {
            if (e.id in h.diterima || e.id in h.diabaikan) penyimpanan.tandaiTersinkron(e.id, e.diubahPada)
        }
        if (bagian.any { it.id in h.diabaikan }) tarikUlangDariAwal(sesi)
    }

    private suspend fun tarikUlangDariAwal(sesi: Sesi) {
        adaDiabaikan = true
        penyimpanan.simpanPenanda(sesi.sub, "0")
    }

    private suspend fun tarikPerubahan(sesi: Sesi, dariAwal: Boolean): Boolean {
        var sejak = if (dariAwal) "0" else penyimpanan.bacaPenanda(sesi.sub)
        var sudahUlang = false
        repeat(MAKS_HALAMAN) {
            when (val h = klien.ambilPerubahan(sesi.token, sejak)) {
                is HasilTarik.Halaman -> {
                    penyimpanan.terapkanPerubahan(sesi.sub, h.halaman)
                    if (!h.halaman.masihAda) return true
                    if (h.halaman.penanda == sejak) return true // berjaga-jaga agar tidak berputar
                    sejak = h.halaman.penanda
                }
                // K-20: hapus penanda dan tarik ulang dari awal (sekali saja per pemeriksaan).
                HasilTarik.PenandaTidakDikenal -> {
                    if (sudahUlang) return false
                    sudahUlang = true
                    sejak = "0"
                    penyimpanan.simpanPenanda(sesi.sub, "0")
                }
                HasilTarik.Gagal -> return false
            }
        }
        return false
    }

    companion object {
        /** Jumlah entri per kiriman (server menerima paling banyak 500). */
        const val UKURAN_KIRIM = 200
        /** Batas jumlah halaman dalam satu pemeriksaan (200 x 1000 baris), supaya tidak berputar tanpa akhir. */
        const val MAKS_HALAMAN = 1000
    }
}
