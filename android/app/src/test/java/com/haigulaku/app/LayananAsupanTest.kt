package com.haigulaku.app

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.PenyimpananLokal
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.AturanBatas
import com.haigulaku.app.layanan.LayananAsupan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Penyimpanan palsu di memori, pengganti Firestore. */
private class PenyimpananPalsu : PenyimpananLokal {
    val entri = MutableStateFlow<List<CatatanAsupan>>(emptyList())
    val batas = MutableStateFlow<Pengaturan?>(null)

    override fun simpanEntri(entri: CatatanAsupan) { this.entri.value = this.entri.value + entri }
    override fun hapusEntri(id: String) { entri.value = entri.value.filterNot { it.id == id } }
    override fun entriPadaTanggal(tanggal: String): Flow<List<CatatanAsupan>> =
        entri.map { d -> d.filter { it.tanggal == tanggal } }
    override fun semuaEntri(): Flow<List<CatatanAsupan>> = entri
    override fun pengaturan(): Flow<Pengaturan?> = batas
    override fun simpanPengaturan(pengaturan: Pengaturan) { batas.value = pengaturan }
}

class LayananAsupanTest {
    private val hari = LocalDate.of(2026, 12, 1)
    private var nomor = 0
    private val simpan = PenyimpananPalsu()
    private val layanan = LayananAsupan(simpan, jam = { 1_000L }, hariIni = { hari }, buatId = { "id-${nomor++}" })

    private fun gagal(blok: () -> Unit): Boolean = try { blok(); false } catch (e: IllegalArgumentException) { true }

    @Test fun entriTersimpanDenganTanggalHariIni() {
        layanan.catatAsupan(" Nasi ", 40.0, SumberInput.MENU)
        val e = simpan.entri.value.single()
        assertEquals("2026-12-01", e.tanggal)
        assertEquals("Nasi", e.namaMakanan)
        assertEquals(SumberInput.MENU, e.sumber)
    }

    // K-27
    @Test fun entriNolGramBolehDanTidakMengubahTotal() = runTest {
        layanan.catatAsupan("Air mineral", 0.0, SumberInput.BARCODE)
        val r = layanan.ringkasanHariIni().first()
        assertEquals(1, r.entri.size)
        assertEquals(0.0, r.totalG, 0.0)
    }

    @Test fun entriNegatifAtauLebihDari1000Ditolak() {
        assertTrue(gagal { layanan.catatAsupan(null, -1.0, SumberInput.MANUAL) })
        assertTrue(gagal { layanan.catatAsupan(null, 1000.1, SumberInput.MANUAL) })
        assertTrue(gagal { layanan.catatAsupan(null, Double.NaN, SumberInput.MANUAL) })
        assertTrue(simpan.entri.value.isEmpty())
        layanan.catatAsupan(null, 1000.0, SumberInput.MANUAL)
        assertEquals(1, simpan.entri.value.size)
    }

    // K-26: nama paling banyak 100 huruf, sama dengan aturan keamanan.
    @Test fun namaPanjangDipotong() {
        layanan.catatAsupan("x".repeat(300), 10.0, SumberInput.OCR)
        assertEquals(AturanBatas.MAKS_NAMA, simpan.entri.value.single().namaMakanan!!.length)
    }

    @Test fun namaKosongMenjadiNull() {
        layanan.catatAsupan("  ", 10.0, SumberInput.MANUAL)
        assertNull(simpan.entri.value.single().namaMakanan)
    }

    @Test fun hapusEntriMenguranginTotalDanPeringatanHilang() = runTest {
        layanan.aturBatas(JenisBatas.KUSTOM, 50.0)
        layanan.catatAsupan("A", 30.0, SumberInput.MANUAL)
        layanan.catatAsupan("B", 30.0, SumberInput.MANUAL)
        assertTrue(layanan.ringkasanHariIni().first().melebihi)
        layanan.hapusEntri("id-1")
        val r = layanan.ringkasanHariIni().first()
        assertEquals(30.0, r.totalG, 0.0)
        assertFalse(r.melebihi)
    }

    @Test fun entriHariLainTidakMasukTotal() = runTest {
        simpan.simpanEntri(CatatanAsupan("lama", "2026-11-30", null, 99.0, SumberInput.MANUAL, 0))
        layanan.catatAsupan(null, 10.0, SumberInput.MANUAL)
        assertEquals(10.0, layanan.ringkasanHariIni().first().totalG, 0.0)
        assertEquals(2, layanan.histori().first().size)
    }

    @Test fun batasStandarTanpaNilaiKustom() = runTest {
        layanan.aturBatas(JenisBatas.KUSTOM, 80.0)
        layanan.aturBatas(JenisBatas.STANDAR, 80.0)
        assertEquals(Pengaturan(JenisBatas.STANDAR, null), simpan.batas.value)
        assertEquals(AturanBatas.BATAS_STANDAR_G, layanan.ringkasanHariIni().first().batasG, 0.0)
    }

    @Test fun batasKustomNolAtauLebihDari1000Ditolak() {
        assertTrue(gagal { layanan.aturBatas(JenisBatas.KUSTOM, 0.0) })
        assertTrue(gagal { layanan.aturBatas(JenisBatas.KUSTOM, 1001.0) })
        assertTrue(gagal { layanan.aturBatas(JenisBatas.KUSTOM, null) })
        assertNull(simpan.batas.value)
    }
}
