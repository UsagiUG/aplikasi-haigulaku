package com.haigulaku.app.ui

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.haigulaku.app.layanan.HasilLogin
import com.haigulaku.app.layanan.LayananAkun
import kotlinx.coroutines.launch

/** Login wajib satu kali (bagian 4 spec). Setelah berhasil, MainActivity menampilkan dashboard. */
@Composable
fun LayarLogin(akun: LayananAkun) {
    val activity = LocalContext.current as Activity
    var pesan by remember { mutableStateOf<String?>(null) }
    var memproses by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(32.dp))
            Text("HaiGulaKu", style = MaterialTheme.typography.displayMedium)
            Text("Catat karbohidrat harian dan dapatkan peringatan bila melebihi batas.", style = MaterialTheme.typography.bodyLarge)
            Text("Masuk satu kali dengan akun Google. Data kamu tercadangkan dan bisa dipulihkan di HP lain.", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Dengan masuk, kamu setuju catatan asupanmu disimpan di akun Google-mu (Firebase). " +
                    "Foto label gizi dikirim ke server OCR untuk dibaca lalu dibuang, tidak disimpan.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            TombolUtama(if (memproses) "Memproses…" else "Masuk dengan Google", enabled = !memproses, onClick = {
                memproses = true
                pesan = null
                scope.launch {
                    when (val h = akun.loginDenganGoogle(activity)) {
                        is HasilLogin.Berhasil -> {}
                        HasilLogin.Dibatalkan -> {}
                        HasilLogin.GagalJaringan -> pesan = "Tidak bisa terhubung. Periksa internet, lalu coba lagi."
                        is HasilLogin.Gagal -> pesan = h.pesan
                    }
                    memproses = false
                }
            })
            pesan?.let { Text(it, color = Merah, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}
