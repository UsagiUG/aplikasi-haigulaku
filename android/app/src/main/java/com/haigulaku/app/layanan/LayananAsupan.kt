package com.haigulaku.app.layanan

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.PenyimpananLokal
import com.haigulaku.app.data.SumberInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Zona waktu HP saat ini dalam bentuk "+07:00" (K-23). UTC ditulis "+00:00", bukan "Z". */
fun zonaWaktuSekarang(): String {
    val offset = ZoneId.systemDefault().rules.getOffset(Instant.now())
    return if (offset.totalSeconds == 0) "+00:00" else offset.id.take(6)
}

data class RingkasanHarian(
    val tanggal: LocalDate,
    val totalG: Double,
    val batasG: Double,
    val jenisBatas: JenisBatas,
    val entri: List<CatatanAsupan>,
) {
    val melebihi: Boolean get() = AturanBatas.melebihi(totalG, batasG)
    val sisaG: Double get() = batasG - totalG
}

/**
 * Pencatatan, total harian, peringatan, histori, hapus entri, dan batas harian.
 * Setiap perubahan disimpan lokal dulu, lalu sinkronisasi dipicu tanpa menunggu (K-04).
 */
class LayananAsupan(
    private val penyimpanan: PenyimpananLokal,
    private val sinkronisasi: LayananSinkronisasi,
    private val jam: () -> Long = System::currentTimeMillis,
    private val hariIni: () -> LocalDate = LocalDate::now,
    private val zonaWaktu: () -> String = ::zonaWaktuSekarang,
) {

    suspend fun catatAsupan(namaMakanan: String?, karbohidratG: Double, sumber: SumberInput) {
        require(karbohidratG > 0) { "Karbohidrat harus lebih dari 0" }
        val sekarang = jam()
        penyimpanan.simpanEntri(
            CatatanAsupan(
                id = UUID.randomUUID().toString(),
                tanggal = hariIni().toString(),
                namaMakanan = namaMakanan?.trim()?.takeIf { it.isNotEmpty() },
                karbohidratG = karbohidratG,
                sumber = sumber,
                dibuatPada = sekarang,
                diubahPada = sekarang,
                zonaWaktu = zonaWaktu(),
            )
        )
        sinkronisasi.kirimPerubahan()
    }

    fun ringkasanHariIni(): Flow<RingkasanHarian> {
        val tanggal = hariIni()
        return combine(
            penyimpanan.entriPadaTanggal(tanggal.toString()),
            penyimpanan.pengaturan(),
        ) { entri, pengaturan ->
            RingkasanHarian(
                tanggal = tanggal,
                totalG = entri.sumOf { it.karbohidratG },
                batasG = AturanBatas.nilaiBatas(pengaturan),
                jenisBatas = pengaturan?.jenisBatas ?: JenisBatas.STANDAR,
                entri = entri,
            )
        }
    }

    fun histori(): Flow<List<CatatanAsupan>> = penyimpanan.semuaEntri()

    /** Jumlah catatan yang ditolak server dan hanya tersimpan di HP ini. */
    fun jumlahDitolakServer(): Flow<Int> = penyimpanan.jumlahDitolakServer()

    suspend fun hapusEntri(id: String) {
        if (penyimpanan.tandaiTerhapus(id, jam()) > 0) sinkronisasi.kirimPerubahan()
    }

    fun pengaturan(): Flow<Pengaturan?> = penyimpanan.pengaturan()

    suspend fun aturBatas(jenis: JenisBatas, nilaiKustomG: Double?) {
        if (jenis == JenisBatas.KUSTOM) require(nilaiKustomG != null && nilaiKustomG > 0) { "Batas harus lebih dari 0" }
        penyimpanan.simpanPengaturan(
            Pengaturan(
                jenisBatas = jenis,
                nilaiKustomG = if (jenis == JenisBatas.KUSTOM) nilaiKustomG else null,
                diubahPada = jam(),
                tersinkron = false,
            )
        )
        sinkronisasi.kirimPerubahan()
    }
}
