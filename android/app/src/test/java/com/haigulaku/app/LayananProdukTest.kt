package com.haigulaku.app

import com.haigulaku.app.layanan.HasilOcr
import com.haigulaku.app.layanan.LayananProduk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayananProdukTest {
    @Test fun balasanLengkap() {
        val h = LayananProduk.bacaBalasanOcr(
            """{"gizi":{"takaran_saji":{"nilai":30,"satuan":"g","kurang_dari":false},
               "karbohidrat_total":{"nilai":21.5,"satuan":"g","kurang_dari":false},
               "sajian_per_kemasan":{"nilai":4}},"baris":[]}"""
        ) as HasilOcr.Berhasil
        assertEquals(21.5, h.gizi.karbohidratG, 0.0)
        assertEquals("30 g", h.gizi.ukuranPorsi)
        assertEquals(4.0, h.gizi.sajianPerKemasan!!, 0.0)
    }

    @Test fun karbohidratTidakAdaTanpaSaran() {
        val h = LayananProduk.bacaBalasanOcr("""{"gizi":{"takaran_saji":{"nilai":30,"satuan":"g"}}}""")
        assertTrue(h is HasilOcr.TidakTerbaca)
        assertNull((h as HasilOcr.TidakTerbaca).saran)
    }

    @Test fun saranDariServerDitampilkan() {
        val h = LayananProduk.bacaBalasanOcr("""{"gizi":{},"saran":"Dekatkan kamera sampai tabel memenuhi bingkai"}""")
        assertEquals("Dekatkan kamera sampai tabel memenuhi bingkai", (h as HasilOcr.TidakTerbaca).saran)
    }

    @Test fun kurangDari() {
        val h = LayananProduk.bacaBalasanOcr("""{"gizi":{"karbohidrat_total":{"nilai":1,"satuan":"g","kurang_dari":true}}}""")
        assertTrue((h as HasilOcr.Berhasil).gizi.kurangDari)
        assertNull(h.gizi.ukuranPorsi)
    }
}

class BalasanOffTest {
    @Test fun perSajianDiutamakan() {
        val h = LayananProduk.bacaBalasanOff(
            """{"status":1,"product":{"product_name":"Biskuit","serving_size":"30 g",
               "nutriments":{"carbohydrates_serving":20.1,"carbohydrates_100g":67}}}"""
        ) as com.haigulaku.app.layanan.HasilBarcode.Ditemukan
        assertEquals(20.1, h.gizi.karbohidratG, 0.0)
        assertEquals("30 g", h.gizi.ukuranPorsi)
        assertEquals("Biskuit", h.gizi.namaProduk)
    }

    @Test fun per100gBilaTanpaSajian() {
        val h = LayananProduk.bacaBalasanOff("""{"status":1,"product":{"nutriments":{"carbohydrates_100g":67}}}""")
            as com.haigulaku.app.layanan.HasilBarcode.Ditemukan
        assertEquals("100 g", h.gizi.ukuranPorsi)
        assertNull(h.gizi.namaProduk)
    }

    @Test fun tanpaKarbohidratDianggapTidakDitemukan() = assertEquals(
        com.haigulaku.app.layanan.HasilBarcode.TidakDitemukan,
        LayananProduk.bacaBalasanOff("""{"status":1,"product":{"product_name":"X","nutriments":{"energy":100}}}"""),
    )

    @Test fun statusNol() = assertEquals(
        com.haigulaku.app.layanan.HasilBarcode.TidakDitemukan,
        LayananProduk.bacaBalasanOff("""{"status":0,"status_verbose":"product not found"}"""),
    )
}

class PenyaringBarcodeTest {
    private val p = com.haigulaku.app.ui.PenyaringBarcode(3)

    @Test fun diterimaSetelahTigaKaliSama() {
        assertNull(p.terima("8991234567890"))
        assertNull(p.terima("8991234567890"))
        assertEquals("8991234567890", p.terima("8991234567890"))
    }

    @Test fun bacaanSalahSaatTertutupSebagianTidakLolos() {
        // Saat barcode dibuka sedikit demi sedikit, bacaan awal bisa salah dan berubah-ubah.
        assertNull(p.terima("1111111111116"))
        assertNull(p.terima("2222222222222"))
        assertNull(p.terima("8991234567890"))
        assertNull(p.terima("8991234567890"))
        assertEquals("8991234567890", p.terima("8991234567890"))
    }

    @Test fun frameKosongTidakMemutusHitungan() {
        p.terima("8991234567890")
        assertNull(p.terima(null))
        p.terima("8991234567890")
        assertEquals("8991234567890", p.terima("8991234567890"))
    }
}

/** Ping /health saat layar scan dibuka (K-25): tidak ditunggu dan tidak berulang dalam 1 menit. */
class BangunkanServerTest {
    @Test fun pingSekaliPerMenit() {
        var jam = 0L
        val dipanggil = mutableListOf<String>()
        val produk = LayananProduk(
            "https://contoh.test/",
            cakupan = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            jam = { jam },
            ping = { dipanggil += it },
        )
        produk.bangunkanServer()
        jam = 30_000
        produk.bangunkanServer()
        assertEquals(listOf("https://contoh.test/health"), dipanggil)
        jam = 61_000
        produk.bangunkanServer()
        assertEquals(2, dipanggil.size)
    }

    @Test fun galatPingDiabaikan() {
        val produk = LayananProduk(
            "https://contoh.test",
            cakupan = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            ping = { throw java.io.IOException("tidak ada internet") },
        )
        produk.bangunkanServer()
    }

    @Test fun tanpaAlamatTidakPing() {
        var dipanggil = false
        LayananProduk("", ping = { dipanggil = true }).bangunkanServer()
        assertEquals(false, dipanggil)
    }
}
