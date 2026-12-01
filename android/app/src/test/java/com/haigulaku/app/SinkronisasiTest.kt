package com.haigulaku.app

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.PenyimpananLokal
import com.haigulaku.app.data.StatusSinkronisasi
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.EntriServer
import com.haigulaku.app.layanan.HalamanPerubahan
import com.haigulaku.app.layanan.HasilKirim
import com.haigulaku.app.layanan.HasilTarik
import com.haigulaku.app.layanan.KlienSinkronisasi
import com.haigulaku.app.layanan.PengaturanServer
import com.haigulaku.app.layanan.Sesi
import com.haigulaku.app.layanan.SinkronisasiServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Penyimpanan lokal di memori, menggantikan Room di unit test. */
private class PenyimpananPalsu : PenyimpananLokal() {
    val entri = linkedMapOf<String, CatatanAsupan>()
    var setelan: Pengaturan? = null
    var status: StatusSinkronisasi? = null

    override suspend fun simpanEntri(entri: CatatanAsupan) { this.entri[entri.id] = entri }
    override fun entriPadaTanggal(tanggal: String): Flow<List<CatatanAsupan>> = flowOf(emptyList())
    override fun semuaEntri(): Flow<List<CatatanAsupan>> = flowOf(emptyList())
    override suspend fun tandaiTerhapus(id: String, waktu: Long): Int {
        val e = entri[id]?.takeIf { it.dihapusPada == null } ?: return 0
        entri[id] = e.copy(dihapusPada = waktu, diubahPada = waktu, tersinkron = false)
        return 1
    }
    override suspend fun entriBelumTersinkron() = entri.values.filter { !it.tersinkron && !it.ditolakServer }
    override suspend fun tandaiDitolakServer(id: String, diubahPada: Long): Int {
        val e = entri[id]?.takeIf { it.diubahPada == diubahPada } ?: return 0
        entri[id] = e.copy(ditolakServer = true)
        return 1
    }
    override fun jumlahDitolakServer(): Flow<Int> =
        flowOf(entri.values.count { it.ditolakServer && it.dihapusPada == null })
    override fun pengaturan(): Flow<Pengaturan?> = flowOf(setelan)
    override suspend fun simpanPengaturan(pengaturan: Pengaturan) { setelan = pengaturan }
    override suspend fun ambilEntri(id: String) = entri[id]
    override suspend fun timpaEntri(entri: CatatanAsupan) { this.entri[entri.id] = entri }
    override suspend fun tandaiTersinkron(id: String, diubahPada: Long): Int {
        val e = entri[id]?.takeIf { it.diubahPada == diubahPada } ?: return 0
        entri[id] = e.copy(tersinkron = true)
        return 1
    }
    override suspend fun pengaturanSekarang() = setelan
    override suspend fun tandaiPengaturanTersinkron(diubahPada: Long): Int {
        val p = setelan?.takeIf { it.diubahPada == diubahPada } ?: return 0
        setelan = p.copy(tersinkron = true)
        return 1
    }
    override suspend fun statusSinkronisasi() = status
    override suspend fun simpanStatusSinkronisasi(status: StatusSinkronisasi) { this.status = status }
}

/** Server palsu: mencatat urutan panggilan dan membalas sesuai skenario. */
private class KlienPalsu : KlienSinkronisasi {
    val log = mutableListOf<String>()
    var internet = true
    var tolakId: String? = null
    var abaikanId: String? = null
    var abaikanBatas = false
    val halaman = mutableMapOf<String, HalamanPerubahan>()
    var penandaTidakDikenal = setOf<String>()

    override suspend fun kirimEntri(token: String, entri: List<CatatanAsupan>): HasilKirim {
        log += "kirim:" + entri.joinToString(",") { it.id }
        if (!internet) return HasilKirim.Gagal
        if (tolakId != null && entri.any { it.id == tolakId }) return HasilKirim.Ditolak
        val (diabaikan, diterima) = entri.map { it.id }.partition { it == abaikanId }
        return HasilKirim.Diterima(diterima.toSet(), diabaikan.toSet())
    }

    override suspend fun kirimPengaturan(token: String, pengaturan: Pengaturan): HasilKirim {
        log += "batas"
        return if (internet) HasilKirim.Diterima(emptySet(), emptySet(), abaikanBatas) else HasilKirim.Gagal
    }

    override suspend fun ambilPerubahan(token: String, sejak: String): HasilTarik {
        log += "tarik:$sejak"
        if (!internet) return HasilTarik.Gagal
        if (sejak in penandaTidakDikenal) return HasilTarik.PenandaTidakDikenal
        return HasilTarik.Halaman(halaman[sejak] ?: HalamanPerubahan(emptyList(), null, sejak, false))
    }
}

class SinkronisasiTest {
    private val db = PenyimpananPalsu()
    private val klien = KlienPalsu()
    private var sesi: Sesi? = Sesi("akun-a", "token")
    private val sync = SinkronisasiServer(db, klien, { sesi }, CoroutineScope(Dispatchers.Unconfined), catat = {})

    private fun entri(id: String, diubah: Long, tersinkron: Boolean = false) =
        CatatanAsupan(id, "2026-11-28", "Nasi", 40.0, SumberInput.MANUAL, diubah, diubah, null, tersinkron)

    private fun dariServer(id: String, diubah: Long, karbo: Double = 60.0) =
        EntriServer(id, "2026-11-28", "Lain", karbo, SumberInput.MENU, diubah, null)

    @Test fun kirimAntreanDuluBaruTarik() = runBlocking {
        db.simpanEntri(entri("a", 100))
        db.setelan = Pengaturan(diubahPada = 50, tersinkron = false)
        assertTrue(sync.periksaSekarang())
        assertEquals(listOf("kirim:a", "batas", "tarik:0"), klien.log)
        assertTrue(db.entri["a"]!!.tersinkron)
        assertTrue(db.setelan!!.tersinkron)
    }

    @Test fun offline_antreanTetapDanTidakMenarik() = runBlocking {
        klien.internet = false
        db.simpanEntri(entri("a", 100))
        assertFalse(sync.periksaSekarang())
        assertFalse(db.entri["a"]!!.tersinkron)
        assertEquals(listOf("kirim:a"), klien.log)
    }

    @Test fun belumLogin_tidakMemanggilServer() = runBlocking {
        sesi = null
        db.simpanEntri(entri("a", 100))
        assertFalse(sync.periksaSekarang())
        assertTrue(klien.log.isEmpty())
    }

    @Test fun satuEntriDitolak_entriLainTetapTerkirim() = runBlocking {
        db.simpanEntri(entri("a", 100))
        db.simpanEntri(entri("b", 101))
        klien.tolakId = "a"
        assertTrue(sync.kirimAntrean())
        assertFalse(db.entri["a"]!!.tersinkron)
        assertTrue(db.entri["a"]!!.ditolakServer)
        assertTrue(db.entri["b"]!!.tersinkron)
    }

    @Test fun entriDitolak_tidakDikirimUlang() = runBlocking {
        db.simpanEntri(entri("a", 100))
        klien.tolakId = "a"
        assertTrue(sync.kirimAntrean())
        klien.log.clear()
        assertTrue(sync.kirimAntrean())
        assertTrue(klien.log.isEmpty())
        assertEquals(1, db.jumlahDitolakServer().first())
    }

    @Test fun halamanBerlanjut_penandaDisimpanSetiapHalaman() = runBlocking {
        klien.halaman["0"] = HalamanPerubahan(listOf(dariServer("x", 10)), null, "1", masihAda = true)
        klien.halaman["1"] = HalamanPerubahan(listOf(dariServer("y", 20)), null, "2", masihAda = false)
        assertTrue(sync.periksaSekarang())
        assertEquals(listOf("tarik:0", "tarik:1"), klien.log)
        assertEquals(setOf("x", "y"), db.entri.keys)
        assertEquals("2", db.bacaPenanda("akun-a"))
        // Pemeriksaan berikutnya melanjutkan dari penanda terakhir.
        klien.log.clear()
        sync.periksaSekarang()
        assertEquals(listOf("tarik:2"), klien.log)
    }

    @Test fun penandaAkunLainTidakDipakai() = runBlocking {
        db.simpanPenanda("akun-b", "99")
        sync.periksaSekarang()
        assertEquals(listOf("tarik:0"), klien.log)
    }

    @Test fun setelahLogin_tarikDariAwal() = runBlocking {
        db.simpanPenanda("akun-a", "5")
        sync.periksaSekarang(dariAwal = true)
        assertEquals(listOf("tarik:0"), klien.log)
    }

    @Test fun penandaTidakDikenal_tarikUlangDariAwal() = runBlocking {
        db.simpanPenanda("akun-a", "57")
        klien.penandaTidakDikenal = setOf("57")
        klien.halaman["0"] = HalamanPerubahan(listOf(dariServer("x", 10)), null, "3", false)
        assertTrue(sync.periksaSekarang())
        assertEquals(listOf("tarik:57", "tarik:0"), klien.log)
        assertEquals("3", db.bacaPenanda("akun-a"))
    }

    @Test fun entriBaruSaatPengirimanGagal_tidakTertimpaOlehServer() = runBlocking {
        // Entri lokal belum terkirim (tidak ada internet saat dikirim), lalu versi lebih lama datang dari server.
        db.simpanEntri(entri("a", 900))
        klien.tolakId = "a"
        klien.halaman["0"] = HalamanPerubahan(listOf(dariServer("a", 800)), null, "1", false)
        sync.periksaSekarang()
        assertEquals(40.0, db.entri["a"]!!.karbohidratG, 0.0)
        assertFalse(db.entri["a"]!!.tersinkron)
    }

    @Test fun hapusDiHpLain_entriHilangDiHpIni() = runBlocking {
        db.simpanEntri(entri("a", 100, tersinkron = true))
        klien.halaman["0"] = HalamanPerubahan(listOf(EntriServer("a", null, null, null, null, 200, 200)), null, "1", false)
        sync.periksaSekarang()
        assertEquals(200L, db.entri["a"]!!.dihapusPada)
    }

    @Test fun entriDihapusSaatPengirimanBerjalan_tetapDiAntrean() = runBlocking {
        val e = entri("a", 100)
        db.simpanEntri(e)
        db.tandaiTerhapus("a", 150)
        // Hasil kiriman versi lama (diubah 100) tidak boleh menandai versi terhapus (diubah 150) sebagai terkirim.
        assertEquals(0, db.tandaiTersinkron("a", 100))
        assertFalse(db.entri["a"]!!.tersinkron)
    }

    // K-23: balasan "diabaikan" -> tandai terkirim, lalu tarik ulang dari awal (penanda 0).
    @Test fun batasDiabaikan_ditandaiTerkirimLaluTarikDariAwal() = runBlocking {
        db.simpanPenanda("akun-a", "5")
        db.setelan = Pengaturan(diubahPada = 50, tersinkron = false)
        klien.abaikanBatas = true
        klien.halaman["0"] = HalamanPerubahan(emptyList(), PengaturanServer(JenisBatas.KUSTOM, 120.0, 60), "7", false)
        assertTrue(sync.periksaSekarang())
        assertEquals(listOf("batas", "tarik:0"), klien.log)
        assertEquals(120.0, db.setelan!!.nilaiKustomG!!, 0.0)
        assertTrue(db.setelan!!.tersinkron)
        assertEquals("7", db.bacaPenanda("akun-a"))
    }

    @Test fun entriDiabaikan_ditandaiTerkirimLaluTarikDariAwal() = runBlocking {
        db.simpanPenanda("akun-a", "5")
        db.simpanEntri(entri("a", 100))
        klien.abaikanId = "a"
        assertTrue(sync.periksaSekarang())
        assertEquals(listOf("kirim:a", "tarik:0"), klien.log)
        assertTrue(db.entri["a"]!!.tersinkron)
    }

    @Test fun pemicuKirim_adaDiabaikan_langsungTarikDariAwal() = runBlocking {
        db.simpanPenanda("akun-a", "5")
        db.setelan = Pengaturan(diubahPada = 50, tersinkron = false)
        klien.abaikanBatas = true
        assertTrue(sync.kirimLaluTarikBilaDiabaikan())
        assertEquals(listOf("batas", "tarik:0"), klien.log)
    }

    @Test fun pemicuKirim_tanpaDiabaikan_tidakMenarik() = runBlocking {
        db.simpanEntri(entri("a", 100))
        assertTrue(sync.kirimLaluTarikBilaDiabaikan())
        assertEquals(listOf("kirim:a"), klien.log)
    }

    @Test fun pemicuKirim_berjalanTanpaMenunggu() {
        db.entri["a"] = entri("a", 100)
        sync.kirimPerubahan()
        assertTrue(db.entri["a"]!!.tersinkron)
        assertNull(db.status)
    }
}
