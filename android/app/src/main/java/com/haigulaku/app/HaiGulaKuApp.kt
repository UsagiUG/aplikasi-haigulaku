package com.haigulaku.app

import android.app.Application
import com.haigulaku.app.data.DatabaseHaiGulaKu
import com.haigulaku.app.layanan.LayananAkun
import com.haigulaku.app.layanan.LayananAsupan
import com.haigulaku.app.layanan.LayananMenu
import com.haigulaku.app.layanan.LayananProduk
import com.haigulaku.app.layanan.LayananSinkronisasi
import com.haigulaku.app.layanan.SinkronisasiBelumAktif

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
        layananSinkronisasi = SinkronisasiBelumAktif()
        layananAsupan = LayananAsupan(db.penyimpananLokal(), layananSinkronisasi)
    }
}

