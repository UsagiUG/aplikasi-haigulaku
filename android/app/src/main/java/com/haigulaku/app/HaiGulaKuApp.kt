package com.haigulaku.app

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.haigulaku.app.data.PenyimpananFirestore
import com.haigulaku.app.layanan.LayananAkun
import com.haigulaku.app.layanan.LayananAsupan
import com.haigulaku.app.layanan.LayananMenu
import com.haigulaku.app.layanan.LayananProduk

/** Tempat membuat layanan satu kali untuk seluruh aplikasi. */
class HaiGulaKuApp : Application() {
    lateinit var layananAsupan: LayananAsupan
        private set
    lateinit var layananAkun: LayananAkun
        private set
    /** Dimuat saat pertama dipakai dari assets/menu.json. */
    val layananMenu: LayananMenu by lazy {
        LayananMenu.dariJson(assets.open("menu.json").bufferedReader().use { it.readText() })
    }
    val layananProduk: LayananProduk by lazy {
        LayananProduk(BuildConfig.SERVER_URL, ambilToken = { layananAkun.ambilToken() })
    }

    override fun onCreate() {
        super.onCreate()
        val auth = FirebaseAuth.getInstance()
        val firestore = FirebaseFirestore.getInstance().apply {
            // Cache offline di HP menjadi penyimpanan lokal (K-25). Sudah bawaan Android,
            // ditulis jelas supaya tidak tergantung pada nilai bawaan.
            firestoreSettings = firestoreSettings {
                setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            }
        }
        layananAkun = LayananAkun(auth, BuildConfig.GOOGLE_CLIENT_ID_WEB)
        layananAsupan = LayananAsupan(PenyimpananFirestore(firestore, uid = { auth.currentUser?.uid }))
    }
}
