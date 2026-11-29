package com.haigulaku.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.layanan.AturanBatas.formatGram
import com.haigulaku.app.layanan.LayananAsupan
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun LayarHistori(layanan: LayananAsupan, kembali: () -> Unit) {
    val aliran = remember(layanan) { layanan.histori() }
    val daftar by aliran.collectAsStateWithLifecycle(initialValue = null)
    var akanDihapus by remember { mutableStateOf<CatatanAsupan?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { BilahAtas("Histori", kembali = kembali) }) { padding ->
        val isi = daftar
        when {
            isi == null -> Text("Memuat…", Modifier.padding(padding).padding(16.dp))
            isi.isEmpty() -> Text("Belum ada catatan.", Modifier.padding(padding).padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                // Kelompokkan per tanggal; urutan dari query sudah terbaru di atas.
                isi.groupBy { it.tanggal }.forEach { (tanggal, entri) ->
                    item(key = "h-$tanggal") {
                        Text(
                            "${tanggalPanjang(LocalDate.parse(tanggal))}  ·  ${formatGram(entri.sumOf { it.karbohidratG })} g",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(entri, key = { it.id }) { e ->
                        BarisEntri(e) { akanDihapus = e }
                    }
                }
            }
        }
    }

    akanDihapus?.let { e ->
        AlertDialog(
            onDismissRequest = { akanDihapus = null },
            title = { Text("Hapus catatan ini?") },
            text = {
                Text("${e.namaMakanan ?: "Tanpa nama"}, ${formatGram(e.karbohidratG)} g.\nCatatan yang dihapus tidak bisa dikembalikan.")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { layanan.hapusEntri(e.id) }
                    akanDihapus = null
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { akanDihapus = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun BarisEntri(e: CatatanAsupan, hapus: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(e.namaMakanan ?: "Tanpa nama", style = MaterialTheme.typography.bodyLarge)
                Text("${formatGram(e.karbohidratG)} g  ·  ${e.sumber.label}", style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = hapus) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus ${e.namaMakanan ?: "catatan"}")
            }
        }
    }
}
