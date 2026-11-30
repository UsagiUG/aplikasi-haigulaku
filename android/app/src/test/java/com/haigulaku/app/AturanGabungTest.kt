package com.haigulaku.app

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.AturanGabung
import com.haigulaku.app.layanan.EntriServer
import com.haigulaku.app.layanan.PengaturanServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AturanGabungTest {
    private fun lokal(diubah: Long, tersinkron: Boolean = true, dihapus: Long? = null, karbo: Double = 40.0) =
        CatatanAsupan("a", "2026-11-28", "Nasi", karbo, SumberInput.MANUAL, 100, diubah, dihapus, tersinkron)

    private fun server(diubah: Long, karbo: Double = 55.0) =
        EntriServer("a", "2026-11-28", "Nasi goreng", karbo, SumberInput.MENU, diubah, null)

    private fun terhapusDiServer(waktu: Long) = EntriServer("a", null, null, null, null, waktu, waktu)

    @Test fun aturan1_terhapusDiServerMenghapusLokal_walauLokalBelumTerkirimDanLebihBaru() {
        val hasil = AturanGabung.gabungEntri(lokal(diubah = 900, tersinkron = false), terhapusDiServer(500))!!
        assertEquals(500L, hasil.dihapusPada)
        assertTrue(hasil.tersinkron)
        assertEquals(40.0, hasil.karbohidratG, 0.0)
    }

    @Test fun aturan1_terhapusDiServerTanpaEntriLokal_tidakDisimpan() {
        assertNull(AturanGabung.gabungEntri(null, terhapusDiServer(500)))
    }

    @Test fun aturan1_sudahTerhapusDanTersinkron_tidakBerubah() {
        assertNull(AturanGabung.gabungEntri(lokal(diubah = 500, dihapus = 500), terhapusDiServer(500)))
    }

    @Test fun aturan2_lokalTerhapus_versiServerDiabaikan() {
        assertNull(AturanGabung.gabungEntri(lokal(diubah = 300, tersinkron = false, dihapus = 300), server(999)))
    }

    @Test fun aturan3_entriBaru_disimpanTersinkron() {
        val hasil = AturanGabung.gabungEntri(null, server(700))!!
        assertTrue(hasil.tersinkron)
        assertEquals(55.0, hasil.karbohidratG, 0.0)
        assertEquals(SumberInput.MENU, hasil.sumber)
        assertEquals(700L, hasil.dibuatPada)
    }

    // K-23: aturan 4 dan 5 tidak membandingkan jam.
    @Test fun aturan4_perubahanLokalBelumTerkirim_tidakTertimpa_apaPunWaktunya() {
        assertNull(AturanGabung.gabungEntri(lokal(diubah = 900, tersinkron = false), server(800)))
        assertNull(AturanGabung.gabungEntri(lokal(diubah = 700, tersinkron = false), server(800)))
    }

    @Test fun aturan5_versiServerDipakai_walauWaktunyaLebihLama() {
        assertEquals(55.0, AturanGabung.gabungEntri(lokal(diubah = 700), server(800))!!.karbohidratG, 0.0)
        val hasil = AturanGabung.gabungEntri(lokal(diubah = 900), server(800))!!
        assertEquals(55.0, hasil.karbohidratG, 0.0)
        assertEquals(800L, hasil.diubahPada)
        assertTrue(hasil.tersinkron)
    }

    @Test fun aturan5_entriSendiri_tanggalDanWaktuDibuatDariServer() {
        val sendiri = CatatanAsupan("a", "2026-12-01", "Nasi", 40.0, SumberInput.MANUAL, 900, 900, null, true, "+07:00")
        val dariServer = EntriServer("a", "2026-11-30", "Nasi", 40.0, SumberInput.MANUAL, 700, null)
        val hasil = AturanGabung.gabungEntri(sendiri, dariServer)!!
        assertEquals("2026-11-30", hasil.tanggal)
        assertEquals(700L, hasil.dibuatPada)
        assertEquals(700L, hasil.diubahPada)
        assertEquals("zona waktu lokal dipertahankan", "+07:00", hasil.zonaWaktu)
    }

    @Test fun aturan5_samaPersis_tidakBerubah() {
        val sama = CatatanAsupan("a", "2026-11-28", "Nasi goreng", 55.0, SumberInput.MENU, 800, 800, null, true)
        assertNull(AturanGabung.gabungEntri(sama, server(800)))
    }

    @Test fun pengaturan_belumAdaDiHp_pakaiServer() {
        val p = AturanGabung.gabungPengaturan(null, PengaturanServer(JenisBatas.KUSTOM, 100.0, 50))!!
        assertEquals(JenisBatas.KUSTOM, p.jenisBatas)
        assertEquals(100.0, p.nilaiKustomG!!, 0.0)
        assertTrue(p.tersinkron)
    }

    @Test fun pengaturan_standarDariServer_tanpaNilaiKustom() {
        val p = AturanGabung.gabungPengaturan(Pengaturan(diubahPada = 10), PengaturanServer(JenisBatas.STANDAR, 130.0, 50))!!
        assertEquals(JenisBatas.STANDAR, p.jenisBatas)
        assertNull(p.nilaiKustomG)
    }

    @Test fun pengaturan_lokalBelumTerkirim_tidakTertimpa_apaPunWaktunya() {
        val lokal = Pengaturan(jenisBatas = JenisBatas.KUSTOM, nilaiKustomG = 90.0, diubahPada = 900, tersinkron = false)
        assertNull(AturanGabung.gabungPengaturan(lokal, PengaturanServer(JenisBatas.KUSTOM, 100.0, 800)))
        assertNull(AturanGabung.gabungPengaturan(lokal, PengaturanServer(JenisBatas.KUSTOM, 100.0, 999)))
    }

    @Test fun pengaturan_tersinkron_versiServerDipakai_walauWaktunyaLebihLama() {
        val p = AturanGabung.gabungPengaturan(Pengaturan(diubahPada = 900), PengaturanServer(JenisBatas.KUSTOM, 100.0, 800))!!
        assertEquals(100.0, p.nilaiKustomG!!, 0.0)
        assertEquals(800L, p.diubahPada)
    }

    @Test fun pengaturan_samaPersis_tidakBerubah() {
        val lokal = Pengaturan(jenisBatas = JenisBatas.KUSTOM, nilaiKustomG = 100.0, diubahPada = 800, tersinkron = true)
        assertNull(AturanGabung.gabungPengaturan(lokal, PengaturanServer(JenisBatas.KUSTOM, 100.0, 800)))
    }
}
