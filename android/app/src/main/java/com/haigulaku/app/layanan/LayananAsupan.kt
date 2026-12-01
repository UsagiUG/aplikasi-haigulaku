package com.haigulaku.app.layanan

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.PenyimpananLokal
import com.haigulaku.app.data.SumberInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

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
 *
 * Setiap perubahan disimpan ke [PenyimpananLokal] tanpa menunggu balasan cloud (K-25).
 * Pengiriman ke cloud dan penerimaan dari perangkat lain diurus Firestore.
 * Data diperiksa dulu dengan batas yang sama dengan aturan keamanan (K-26), karena tulisan
 * yang ditolak Firestore dibatalkan di HP tanpa pesan.
 */
class LayananAsupan(
    private val penyimpanan: PenyimpananLokal,
    private val jam: () -> Long = System::currentTimeMillis,
    private val hariIni: () -> LocalDate = LocalDate::now,
    private val buatId: () -> String = { UUID.randomUUID().toString() },
) {

    /** Mencatat satu entri. [karbohidratG] harus 0 sampai 1000 g (K-27). */
    fun catatAsupan(namaMakanan: String?, karbohidratG: Double, sumber: SumberInput) {
        require(AturanBatas.gramEntriSah(karbohidratG)) { "Karbohidrat harus 0 sampai 1000 g" }
        penyimpanan.simpanEntri(
            CatatanAsupan(
                id = buatId(),
                tanggal = hariIni().toString(),
                namaMakanan = AturanBatas.rapikanNama(namaMakanan),
                karbohidratG = karbohidratG,
                sumber = sumber,
                dibuatPada = jam(),
            )
        )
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

    /** Menghapus entri. Tidak bisa dibatalkan (K-25), jadi layar meminta konfirmasi dulu. */
    fun hapusEntri(id: String) = penyimpanan.hapusEntri(id)

    fun pengaturan(): Flow<Pengaturan?> = penyimpanan.pengaturan()

    /** Batas kustom harus lebih dari 0 sampai 1000 g (bagian 4 spec, K-26). */
    fun aturBatas(jenis: JenisBatas, nilaiKustomG: Double?) {
        if (jenis == JenisBatas.KUSTOM) {
            require(nilaiKustomG != null && AturanBatas.gramBatasSah(nilaiKustomG)) { "Batas harus lebih dari 0 sampai 1000 g" }
        }
        penyimpanan.simpanPengaturan(
            Pengaturan(
                jenisBatas = jenis,
                nilaiKustomG = if (jenis == JenisBatas.KUSTOM) nilaiKustomG else null,
            )
        )
    }
}
