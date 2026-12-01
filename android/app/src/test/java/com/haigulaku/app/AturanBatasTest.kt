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
        assertEquals(100.0, AturanBatas.nilaiBatas(Pengaturan(jenisBatas = JenisBatas.KUSTOM, nilaiKustomG = 100.0)), 0.0)

    @Test fun samaDenganBatasBelumMelebihi() = assertFalse(AturanBatas.melebihi(130.0, 130.0))

    @Test fun diAtasBatasMelebihi() = assertTrue(AturanBatas.melebihi(130.5, 130.0))

    @Test fun bacaGramTerimaKoma() = assertEquals(12.5, AturanBatas.bacaGram(" 12,5 ")!!, 0.0)

    @Test fun bacaGramTolakNolNegatifDanTeks() {
        assertNull(AturanBatas.bacaGram("0"))
        assertNull(AturanBatas.bacaGram("-5"))
        assertNull(AturanBatas.bacaGram("abc"))
        assertNull(AturanBatas.bacaGram(""))
        assertNull(AturanBatas.bacaGram("5000"))
    }

    @Test fun bacaGramPalingBanyak1000SamaDenganServer() {
        assertEquals(1000.0, AturanBatas.bacaGram("1000")!!, 0.0)
        assertNull(AturanBatas.bacaGram("1000,5"))
        assertNull(AturanBatas.bacaGram("2000"))
    }

    @Test fun formatGram() {
        assertEquals("54", AturanBatas.formatGram(54.0))
        assertEquals("54,5", AturanBatas.formatGram(54.5))
    }
}
