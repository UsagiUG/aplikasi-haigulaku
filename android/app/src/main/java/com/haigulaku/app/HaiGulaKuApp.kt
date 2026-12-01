package com.haigulaku.app

import android.app.Application
import com.haigulaku.app.data.DatabaseHaiGulaKu
import com.haigulaku.app.layanan.LayananAkun
import com.haigulaku.app.layanan.LayananAsupan
import com.haigulaku.app.layanan.LayananMenu
import com.haigulaku.app.layanan.LayananProduk
import com.haigulaku.app.layanan.KlienHttpSinkronisasi
import com.haigulaku.app.layanan.LayananSinkronisasi
import com.haigulaku.app.layanan.Sesi
import com.haigulaku.app.layanan.SinkronisasiBelumAktif
import com.haigulaku.app.layanan.SinkronisasiServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Tempat membuat layanan satu kali untuk seluruh aplikasi. */
class HaiGulaKuApp : Application() {
    lateinit var layananAsupan: LayananAsupan
        private set
    /** Dimuat saat pertama dipakai dari assets/menu.json. */
    val layananMenu: LayananMenu by lazy {
        LayananMenu.dariJson(assets.open("menu.json").bufferedReader().use { it.readText() })
    }
    val layananAkun: LayananAkun by lazy {
        LayananAkun(this, BuildConfig.SERVER_URL, BuildConfig.GOOGLE_CLIENT_ID_WEB)
    }
    val layananProduk: LayananProduk by lazy {
        LayananProduk(BuildConfig.SERVER_URL, ambilToken = { layananAkun.ambilToken() })
    }
    lateinit var layananSinkronisasi: LayananSinkronisasi
        private set

    override fun onCreate() {
        super.onCreate()
        val db = DatabaseHaiGulaKu.buat(this)
        // Alamat server sinkronisasi (gradle.properties haigulaku.syncUrl). Tidak pernah kosong:
        // build gagal bila belum diisi, dan alamat server OCR tidak dipakai sebagai pengganti (K-24).
        val alamatSync = BuildConfig.SYNC_URL
        layananSinkronisasi = if (alamatSync.isBlank()) SinkronisasiBelumAktif() else SinkronisasiServer(
            penyimpanan = db.penyimpananLokal(),
            klien = KlienHttpSinkronisasi(alamatSync),
            ambilSesi = {
                val akun = layananAkun.akun.value
                val token = if (akun != null) layananAkun.ambilToken() else null
                if (akun != null && token != null) Sesi(akun.sub, token) else null
            },
            // Berjalan selama proses aplikasi hidup; tidak dibatalkan saat layar berganti.
            cakupan = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
        layananAsupan = LayananAsupan(db.penyimpananLokal(), layananSinkronisasi)
    }
}
