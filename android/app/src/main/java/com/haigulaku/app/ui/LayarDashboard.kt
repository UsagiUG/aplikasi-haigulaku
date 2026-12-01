package com.haigulaku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.haigulaku.app.BuildConfig
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.layanan.AturanBatas.formatGram
import com.haigulaku.app.layanan.LayananAsupan

@Composable
fun LayarDashboard(
    layanan: LayananAsupan,
    keCariMenu: () -> Unit,
    keScanBarcode: () -> Unit,
    keScanLabel: () -> Unit,
    keInputManual: () -> Unit,
    keHistori: () -> Unit,
    keAturBatas: () -> Unit,
) {
    val aliran = remember(layanan) { layanan.ringkasanHariIni() }
    val ringkasan by aliran.collectAsStateWithLifecycle(initialValue = null)
    val aliranDitolak = remember(layanan) { layanan.jumlahDitolakServer() }
    val jumlahDitolak by aliranDitolak.collectAsStateWithLifecycle(initialValue = 0)

    Scaffold(topBar = { BilahAtas("HaiGulaKu") }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val r = ringkasan
            if (r == null) {
                Text("Memuat…")
            } else {
                Text(tanggalPanjang(r.tanggal), style = MaterialTheme.typography.bodyLarge)
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (r.melebihi) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Karbohidrat hari ini", style = MaterialTheme.typography.titleMedium)
                        Text("${formatGram(r.totalG)} g", style = MaterialTheme.typography.displayMedium)
                        val jenis = if (r.jenisBatas == JenisBatas.STANDAR) "standar" else "kustom"
                        Text("Batas harian: ${formatGram(r.batasG)} g ($jenis)", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { (r.totalG / r.batasG).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(14.dp),
                            color = if (r.melebihi) Merah else Hijau,
                            strokeCap = StrokeCap.Round,
                        )
                        Spacer(Modifier.height(12.dp))
                        if (r.melebihi) {
                            Text(
                                "⚠ Melebihi batas harian sebanyak ${formatGram(-r.sisaG)} g",
                                style = MaterialTheme.typography.titleMedium,
                                color = Merah,
                            )
                        } else {
                            Text("Sisa ${formatGram(r.sisaG)} g sebelum batas", style = MaterialTheme.typography.titleMedium, color = Hijau)
                        }
                    }
                }
                Text("${r.entri.size} catatan hari ini", style = MaterialTheme.typography.bodyMedium)
            }
            if (jumlahDitolak > 0) {
                // Entri yang ditolak server tetap dihitung di HP ini, tetapi tidak ikut tersimpan di akun.
                Text(
                    "$jumlahDitolak catatan ditolak server dan hanya tersimpan di HP ini, " +
                        "sehingga tidak ikut dipulihkan di HP lain. Biasanya karena karbohidratnya lebih dari 1000 g.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Merah,
                )
            }

            Spacer(Modifier.height(8.dp))
            TombolUtama("Cari menu", keCariMenu)
            TombolUtama("Scan barcode", keScanBarcode)
            TombolUtama("Scan label gizi", keScanLabel)
            TombolKedua("Input karbohidrat manual", keInputManual)
            TombolKedua("Lihat histori", keHistori)
            TombolKedua("Atur batas harian", keAturBatas)
            Spacer(Modifier.height(16.dp))
            // Penanda build, supaya jelas versi mana yang terpasang di HP.
            Text(
                "Versi ${BuildConfig.VERSION_NAME} · ${BuildConfig.GIT_HASH} · ${BuildConfig.WAKTU_BUILD}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
