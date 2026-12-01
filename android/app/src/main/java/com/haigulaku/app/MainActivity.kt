package com.haigulaku.app

import android.os.Bundle
import java.lang.ref.WeakReference
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.haigulaku.app.ui.LayarAturBatas
import com.haigulaku.app.ui.LayarBarcode
import com.haigulaku.app.ui.LayarCariMenu
import com.haigulaku.app.ui.LayarDetailMenu
import com.haigulaku.app.ui.LayarDashboard
import com.haigulaku.app.ui.LayarHistori
import com.haigulaku.app.ui.LayarInputManual
import com.haigulaku.app.ui.LayarLogin
import com.haigulaku.app.ui.LayarOcr
import com.haigulaku.app.ui.TemaHaiGulaKu

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as HaiGulaKuApp
        val asupan = app.layananAsupan
        val menu = app.layananMenu

        val akunLayanan = app.layananAkun
        akunLayanan.aktivitas = WeakReference(this)

        setContent {
            TemaHaiGulaKu {
                val akun by akunLayanan.akun.collectAsStateWithLifecycle()
                // Login wajib (bagian 4 spec). Tidak ada lagi jalan pintas versi debug, karena aturan
                // keamanan Firestore menolak data tanpa login (K-25). Setelah login, data akun di
                // Firestore terbaca otomatis oleh layar (Pulihkan Data).
                if (akun == null) {
                    LayarLogin(akunLayanan)
                    return@TemaHaiGulaKu
                }
                val nav = rememberNavController()
                NavHost(nav, startDestination = "dashboard") {
                    composable("dashboard") {
                        LayarDashboard(
                            asupan,
                            keCariMenu = { nav.navigate("menu") },
                            keScanBarcode = { nav.navigate("barcode") },
                            keScanLabel = { nav.navigate("ocr") },
                            keInputManual = { nav.navigate("manual") },
                            keHistori = { nav.navigate("histori") },
                            keAturBatas = { nav.navigate("batas") },
                        )
                    }
                    composable("menu") {
                        LayarCariMenu(menu, pilih = { nav.navigate("menu/${it.id}") }) { nav.popBackStack() }
                    }
                    composable("menu/{id}") { entry ->
                        val m = entry.arguments?.getString("id")?.let { menu.ambilMenu(it) }
                        if (m == null) nav.popBackStack()
                        else LayarDetailMenu(
                            m, asupan,
                            tersimpan = { nav.popBackStack("dashboard", inclusive = false) },
                            kembali = { nav.popBackStack() },
                        )
                    }
                    composable("barcode") {
                        LayarBarcode(
                            app.layananProduk, asupan,
                            keOcr = { nav.navigate("ocr?dariBarcode=true") { popUpTo("barcode") { inclusive = true } } },
                            keManual = { nav.navigate("manual") { popUpTo("barcode") { inclusive = true } } },
                            tersimpan = { nav.popBackStack("dashboard", inclusive = false) },
                            kembali = { nav.popBackStack() },
                        )
                    }
                    composable(
                        "ocr?dariBarcode={dariBarcode}",
                        arguments = listOf(navArgument("dariBarcode") { type = NavType.BoolType; defaultValue = false }),
                    ) { entry ->
                        LayarOcr(
                            app.layananProduk, asupan,
                            tersimpan = { nav.popBackStack("dashboard", inclusive = false) },
                            kembali = { nav.popBackStack() },
                            pesanAwal = if (entry.arguments?.getBoolean("dariBarcode") == true)
                                "Foto tabel gizi pada kemasan produk tadi." else null,
                        )
                    }
                    composable("manual") { LayarInputManual(asupan) { nav.popBackStack() } }
                    composable("histori") { LayarHistori(asupan) { nav.popBackStack() } }
                    composable("batas") { LayarAturBatas(asupan) { nav.popBackStack() } }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val app = application as HaiGulaKuApp
        app.layananAkun.aktivitas = WeakReference(this)
    }
}
