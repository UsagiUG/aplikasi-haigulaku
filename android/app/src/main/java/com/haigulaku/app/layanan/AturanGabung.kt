package com.haigulaku.app.layanan

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.SumberInput

/** Satu entri dari server (K-20). Entri terhapus hanya membawa id, diubahPada, dan dihapusPada. */
data class EntriServer(
    val id: String,
    val tanggal: String?,
    val namaMakanan: String?,
    val karbohidratG: Double?,
    val sumber: SumberInput?,
    val diubahPada: Long,
    val dihapusPada: Long?,
)

data class PengaturanServer(val jenisBatas: JenisBatas, val nilaiBatasG: Double, val diubahPada: Long)

/** Satu halaman balasan cek berkala. [penanda] disimpan apa adanya, tidak dihitung. */
data class HalamanPerubahan(
    val entri: List<EntriServer>,
    val pengaturan: PengaturanServer?,
    val penanda: String,
    val masihAda: Boolean,
)

/**
 * Aturan gabung di aplikasi (K-20, aturan 4 dan 5 diganti K-23), murni tanpa Android supaya mudah diuji.
 * Setiap fungsi mengembalikan versi yang harus ditulis ke penyimpanan lokal, atau null bila
 * tidak ada yang perlu diubah.
 *
 * Aplikasi tidak membandingkan jam (K-23): jam HP dan waktu terkoreksi server bukan ukuran yang
 * sama. Server yang memutuskan versi mana yang menang; aplikasi memakai versi server, kecuali ada
 * perubahan lokal yang belum terkirim.
 */
object AturanGabung {

    fun gabungEntri(lokal: CatatanAsupan?, server: EntriServer): CatatanAsupan? {
        // 1. Entri dari server terhapus: hapus juga di HP, apa pun keadaan lokalnya (penghapusan final).
        //    Entri yang belum pernah ada di HP tidak perlu disimpan.
        if (server.dihapusPada != null) {
            if (lokal == null) return null
            val hasil = lokal.copy(dihapusPada = server.dihapusPada, diubahPada = server.diubahPada, tersinkron = true)
            return hasil.takeIf { it != lokal }
        }
        // 2. Entri lokal sudah terhapus: tetap terhapus, versi server diabaikan.
        if (lokal?.dihapusPada != null) return null

        val versiServer = keCatatan(server, zonaWaktu = lokal?.zonaWaktu) ?: return null
        // 3. Belum ada di HP: simpan apa adanya, sudah tersinkron.
        if (lokal == null) return versiServer
        // 4. Ada perubahan lokal yang belum terkirim: pertahankan (akan dikirim, server memutuskan).
        if (!lokal.tersinkron) return null
        // 5. Selain itu: pakai versi server, termasuk tanggal dan waktu terkoreksinya.
        return versiServer.takeIf { it != lokal }
    }

    /** Pengaturan: aturan 4 dan 5 yang sama. */
    fun gabungPengaturan(lokal: Pengaturan?, server: PengaturanServer): Pengaturan? {
        val versiServer = Pengaturan(
            jenisBatas = server.jenisBatas,
            nilaiKustomG = if (server.jenisBatas == JenisBatas.KUSTOM) server.nilaiBatasG else null,
            diubahPada = server.diubahPada,
            tersinkron = true,
        )
        if (lokal == null) return versiServer
        if (!lokal.tersinkron) return null
        return versiServer.takeIf { it != lokal }
    }

    /** Null bila data entri dari server tidak lengkap (seharusnya tidak terjadi); entri itu dilewati. */
    private fun keCatatan(s: EntriServer, zonaWaktu: String?): CatatanAsupan? {
        val tanggal = s.tanggal ?: return null
        val karbo = s.karbohidratG ?: return null
        val sumber = s.sumber ?: return null
        return CatatanAsupan(
            id = s.id,
            tanggal = tanggal,
            namaMakanan = s.namaMakanan,
            karbohidratG = karbo,
            sumber = sumber,
            // Entri tidak bisa diubah, jadi waktu diubah dari server = waktu dicatat yang sudah
            // terkoreksi (K-23). Dipakai juga untuk entri milik HP ini sendiri.
            dibuatPada = s.diubahPada,
            diubahPada = s.diubahPada,
            dihapusPada = null,
            tersinkron = true,
            zonaWaktu = zonaWaktu,
        )
    }
}
