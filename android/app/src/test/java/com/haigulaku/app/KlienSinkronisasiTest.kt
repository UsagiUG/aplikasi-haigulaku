package com.haigulaku.app

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.KlienHttpSinkronisasi
import com.haigulaku.app.layanan.zonaWaktuSekarang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bentuk data sesuai kontrak K-20 dan model.py spike-sync. */
class KlienSinkronisasiTest {
    @Test fun waktuDariServerEnamDigitPecahan() {
        val ms = KlienHttpSinkronisasi.bacaWaktu("2026-11-28T07:00:00.123000Z")
        assertEquals("2026-11-28T07:00:00.123Z", KlienHttpSinkronisasi.keTeksWaktu(ms))
    }

    @Test fun entriDikirimDenganNamaFieldServer() {
        val e = CatatanAsupan("id-1", "2026-11-28", null, 40.0, SumberInput.OCR, 1, 1_000, null, false, "+07:00")
        val o = KlienHttpSinkronisasi.entriKeJson(e, dikirimPada = 2_000)
        assertEquals("ocr", o.getString("sumber"))
        assertTrue(o.isNull("nama_makanan"))
        assertTrue(o.isNull("dihapus_pada"))
        assertEquals("1970-01-01T00:00:01Z", o.getString("diubah_pada"))
        assertEquals("1970-01-01T00:00:02Z", o.getString("dikirim_pada"))
        assertEquals("+07:00", o.getString("zona_waktu"))
        assertEquals(
            setOf("id", "tanggal", "nama_makanan", "karbohidrat_g", "sumber", "diubah_pada", "dihapus_pada", "dikirim_pada", "zona_waktu"),
            o.keys().asSequence().toSet(),
        )
    }

    @Test fun entriTanpaZonaWaktu_memakaiZonaSaatIni() {
        val e = CatatanAsupan("id-1", "2026-11-28", null, 40.0, SumberInput.OCR, 1, 1_000, null, false)
        assertEquals(zonaWaktuSekarang(), KlienHttpSinkronisasi.entriKeJson(e, 2_000).getString("zona_waktu"))
    }

    @Test fun namaPanjangDipotong100Huruf() {
        val e = CatatanAsupan("id-1", "2026-11-28", "a".repeat(150), 40.0, SumberInput.BARCODE, 1, 1_000, null, false, "+07:00")
        assertEquals(100, KlienHttpSinkronisasi.entriKeJson(e, 2_000).getString("nama_makanan").length)
    }

    @Test fun zonaWaktuSekarang_bentukTandaJamMenit() {
        assertTrue(Regex("^[+-]\\d{2}:\\d{2}$").matches(zonaWaktuSekarang()))
    }

    @Test fun batasStandarDikirimDenganNilaiYangDipakai() {
        val o = KlienHttpSinkronisasi.pengaturanKeJson(Pengaturan(jenisBatas = JenisBatas.STANDAR, diubahPada = 5), dikirimPada = 9)
        assertEquals("standar", o.getString("jenis_batas"))
        assertTrue(o.getDouble("nilai_batas_g") > 0)
        assertEquals("1970-01-01T00:00:00.009Z", o.getString("dikirim_pada"))
    }

    @Test fun statusPengaturanDiabaikan() {
        assertTrue(KlienHttpSinkronisasi.statusDiabaikan("""{"status":"diabaikan"}"""))
        assertFalse(KlienHttpSinkronisasi.statusDiabaikan("""{"status":"diterima"}"""))
        assertFalse(KlienHttpSinkronisasi.statusDiabaikan("bukan json"))
    }

    @Test fun halamanContohK20() {
        val h = KlienHttpSinkronisasi.bacaHalaman(
            """{"entri":[
                {"id":"u1","tanggal":"2026-11-28","nama_makanan":"Nasi goreng","karbohidrat_g":54.5,
                 "sumber":"menu","diubah_pada":"2026-11-28T07:00:00.000000Z","dihapus_pada":null},
                {"id":"u2","tanggal":null,"nama_makanan":null,"karbohidrat_g":null,
                 "sumber":null,"diubah_pada":"2026-11-28T08:00:00.000000Z","dihapus_pada":"2026-11-28T08:00:00.000000Z"}],
               "pengaturan":{"jenis_batas":"kustom","nilai_batas_g":130,"diubah_pada":"2026-11-28T07:00:00.000000Z"},
               "penanda":"57","masih_ada":false}"""
        )!!
        assertEquals("57", h.penanda)
        assertFalse(h.masihAda)
        assertEquals(SumberInput.MENU, h.entri[0].sumber)
        assertEquals(54.5, h.entri[0].karbohidratG!!, 0.0)
        assertNull(h.entri[1].karbohidratG)
        assertTrue(h.entri[1].dihapusPada != null)
        assertEquals(JenisBatas.KUSTOM, h.pengaturan!!.jenisBatas)
    }

    @Test fun pengaturanNull() {
        val h = KlienHttpSinkronisasi.bacaHalaman("""{"entri":[],"pengaturan":null,"penanda":"0","masih_ada":false}""")!!
        assertNull(h.pengaturan)
    }

    @Test fun balasanRusakMenjadiNull() {
        assertNull(KlienHttpSinkronisasi.bacaHalaman("bukan json"))
        assertNull(KlienHttpSinkronisasi.bacaHalaman("""{"entri":[]}"""))
    }

    @Test fun hasilKirimEntri() {
        val h = KlienHttpSinkronisasi.bacaHasilKirimEntri("""{"diterima":["a","b"],"diabaikan":["c"]}""")!!
        assertEquals(setOf("a", "b"), h.diterima)
        assertEquals(setOf("c"), h.diabaikan)
    }
}
