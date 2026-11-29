package com.haigulaku.app

import com.haigulaku.app.data.Menu
import com.haigulaku.app.layanan.LayananMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LayananMenuTest {
    private val layanan = LayananMenu(
        listOf(
            Menu("a", "Soto ayam", 12.0, "1 mangkuk", "Soto Lamongan, kuah kuning"),
            Menu("b", "Soto Betawi", 15.0, "1 mangkuk", "Kuah santan"),
            Menu("c", "Gudeg", 25.0, "1 porsi", "Gudeg Yogyakarta, kering"),
            Menu("d", "Gudeg", 20.0, "1 porsi", "Gudeg Solo, basah"),
            Menu("e", "Nasi goreng", 55.0, "1 piring", "Nasi goreng kecap"),
        )
    )

    @Test fun cariTidakPekaHurufBesar() = assertEquals(2, layanan.cariMenu("SOTO").size)

    @Test fun cariSemuaKataHarusCocok() = assertEquals(listOf("a"), layanan.cariMenu("soto lamongan").map { it.id })

    @Test fun namaSamaTetapMunculDuaDuanya() = assertEquals(setOf("c", "d"), layanan.cariMenu("gudeg").map { it.id }.toSet())

    @Test fun namaDiDepanDiurutkanLebihDulu() = assertEquals("e", layanan.cariMenu("nasi").first().id)

    @Test fun kueriKosongMenampilkanSemua() = assertEquals(5, layanan.cariMenu("  ").size)

    @Test fun tidakDitemukan() = assertTrue(layanan.cariMenu("pizza").isEmpty())

    @Test fun berkasMenuJsonValid() {
        val json = File("src/main/assets/menu.json").readText()
        val semua = LayananMenu.dariJson(json).cariMenu("")
        assertTrue(semua.size >= 10)
        assertEquals("id menu harus unik", semua.size, semua.map { it.id }.toSet().size)
        assertTrue(semua.all { it.karbohidratG > 0 })
    }
}
