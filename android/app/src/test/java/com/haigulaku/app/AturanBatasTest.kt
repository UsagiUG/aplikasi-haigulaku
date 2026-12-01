package com.haigulaku.app

import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.layanan.AturanBatas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AturanBatasTest {
    @Test fun batasStandarBilaBelumDiatur() =
        assertEquals(AturanBatas.BATAS_STANDAR_G, AturanBatas.nilaiBatas(null), 0.0)

    @Test fun batasKustomDipakai() =
        assertEquals(100.0, AturanBatas.nilaiBatas(Pengaturan(JenisBatas.KUSTOM, 100.0)), 0.0)

    @Test fun samaDenganBatasBelumMelebihi() = assertFalse(AturanBatas.melebihi(130.0, 130.0))

    @Test fun diAtasBatasMelebihi() = assertTrue(AturanBatas.melebihi(130.5, 130.0))

    @Test fun bacaGramTerimaKoma() = assertEquals(12.5, AturanBatas.bacaGramEntri(" 12,5 ")!!, 0.0)

    // K-27: entri boleh 0 sampai 1000 g.
    @Test fun entriNolBoleh() = assertEquals(0.0, AturanBatas.bacaGramEntri("0")!!, 0.0)

    @Test fun entriTolakNegatifTeksDanLebihDari1000() {
        assertNull(AturanBatas.bacaGramEntri("-5"))
        assertNull(AturanBatas.bacaGramEntri("abc"))
        assertNull(AturanBatas.bacaGramEntri(""))
        assertNull(AturanBatas.bacaGramEntri("1000,5"))
        assertNull(AturanBatas.bacaGramEntri("NaN"))
        assertNull(AturanBatas.bacaGramEntri("Infinity"))
        assertEquals(1000.0, AturanBatas.bacaGramEntri("1000")!!, 0.0)
    }

    // Batas asupan kustom tetap lebih dari 0 (bagian 4 spec, K-26).
    @Test fun batasKustomTolakNol() {
        assertNull(AturanBatas.bacaGramBatas("0"))
        assertNull(AturanBatas.bacaGramBatas("-1"))
        assertNull(AturanBatas.bacaGramBatas("1001"))
        assertEquals(0.5, AturanBatas.bacaGramBatas("0,5")!!, 0.0)
        assertEquals(1000.0, AturanBatas.bacaGramBatas("1000")!!, 0.0)
    }

    @Test fun namaDirapikanDanDipotong100Huruf() {
        assertNull(AturanBatas.rapikanNama("   "))
        assertNull(AturanBatas.rapikanNama(null))
        assertEquals("Nasi", AturanBatas.rapikanNama("  Nasi "))
        assertEquals(100, AturanBatas.rapikanNama("a".repeat(150))!!.length)
    }

    @Test fun formatGram() {
        assertEquals("54", AturanBatas.formatGram(54.0))
        assertEquals("54,5", AturanBatas.formatGram(54.5))
    }
}
