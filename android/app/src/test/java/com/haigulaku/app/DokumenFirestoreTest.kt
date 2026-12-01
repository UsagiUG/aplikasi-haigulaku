package com.haigulaku.app

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.DokumenFirestore
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.SumberInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

/** Nama field harus sama dengan android/firestore.rules (K-26). */
class DokumenFirestoreTest {
    private val entri = CatatanAsupan("e1", "2026-12-01", "Teh manis", 25.5, SumberInput.OCR, 1_764_550_000_000)

    @Test fun fieldEntriSamaDenganAturanKeamanan() {
        val d = DokumenFirestore.dariEntri(entri)
        assertEquals(setOf("tanggal", "nama_makanan", "karbohidrat_g", "sumber", "dibuat_pada"), d.keys)
        assertEquals("ocr", d["sumber"])
        assertEquals(Date(1_764_550_000_000), d["dibuat_pada"])
    }

    @Test fun entriBolakBalik() = assertEquals(entri, DokumenFirestore.keEntri("e1", DokumenFirestore.dariEntri(entri)))

    @Test fun namaKosongTetapAdaSebagaiNull() {
        val d = DokumenFirestore.dariEntri(entri.copy(namaMakanan = null))
        assertEquals(true, d.containsKey("nama_makanan"))
        assertNull(d["nama_makanan"])
    }

    @Test fun angkaBulatDariFirestoreDibacaSebagaiDouble() {
        val d = DokumenFirestore.dariEntri(entri).toMutableMap().apply { put("karbohidrat_g", 30L) }
        assertEquals(30.0, DokumenFirestore.keEntri("e1", d)!!.karbohidratG, 0.0)
    }

    @Test fun entriRusakDilewati() {
        val asli = DokumenFirestore.dariEntri(entri)
        assertNull(DokumenFirestore.keEntri("e1", asli + ("karbohidrat_g" to -1.0)))
        assertNull(DokumenFirestore.keEntri("e1", asli + ("karbohidrat_g" to 2000.0)))
        assertNull(DokumenFirestore.keEntri("e1", asli + ("sumber" to "lain")))
        assertNull(DokumenFirestore.keEntri("e1", asli - "tanggal"))
    }

    @Test fun fieldBatasSamaDenganAturanKeamanan() {
        assertEquals(
            mapOf("jenis_batas" to "kustom", "nilai_kustom_g" to 80.0),
            DokumenFirestore.dariPengaturan(Pengaturan(JenisBatas.KUSTOM, 80.0)),
        )
        assertEquals(
            mapOf("jenis_batas" to "standar", "nilai_kustom_g" to null),
            DokumenFirestore.dariPengaturan(Pengaturan(JenisBatas.STANDAR, 80.0)),
        )
    }

    @Test fun batasBolakBalikDanRusak() {
        val p = Pengaturan(JenisBatas.KUSTOM, 75.0)
        assertEquals(p, DokumenFirestore.kePengaturan(DokumenFirestore.dariPengaturan(p)))
        assertNull(DokumenFirestore.kePengaturan(null))
        assertNull(DokumenFirestore.kePengaturan(mapOf("jenis_batas" to "kustom", "nilai_kustom_g" to 0.0)))
        assertNull(DokumenFirestore.kePengaturan(mapOf("jenis_batas" to "lain")))
    }

    @Test fun urutanTerbaruDiAtas() {
        val a = entri.copy(id = "a", tanggal = "2026-11-30", dibuatPada = 5)
        val b = entri.copy(id = "b", tanggal = "2026-12-01", dibuatPada = 1)
        val c = entri.copy(id = "c", tanggal = "2026-12-01", dibuatPada = 2)
        assertEquals(listOf("c", "b", "a"), listOf(a, b, c).sortedWith(DokumenFirestore.urutanTerbaru).map { it.id })
    }
}
