package com.haigulaku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.haigulaku.app.data.Menu
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.AturanBatas
import com.haigulaku.app.layanan.AturanBatas.formatGram
import com.haigulaku.app.layanan.LayananAsupan
import kotlinx.coroutines.launch

/** Halaman detail menu: keterangan, ukuran porsi, pilih jumlah porsi, lalu simpan. */
@Composable
fun LayarDetailMenu(menu: Menu, asupan: LayananAsupan, tersimpan: () -> Unit, kembali: () -> Unit) {
    // Jumlah porsi dalam kelipatan setengah: disimpan sebagai jumlah "setengah porsi".
    var setengah by rememberSaveable { mutableStateOf(2) }
    var menyimpan by rememberSaveable { mutableStateOf(false) }
    val porsi = setengah / 2.0
    val total = menu.karbohidratG * porsi
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { BilahAtas("Detail menu", kembali = kembali) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(menu.nama, style = MaterialTheme.typography.headlineSmall)
            Text(menu.keterangan, style = MaterialTheme.typography.bodyLarge)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("1 porsi = ${menu.ukuranPorsi}", style = MaterialTheme.typography.bodyLarge)
                    Text("Karbohidrat per porsi: ${formatGram(menu.karbohidratG)} g", style = MaterialTheme.typography.bodyLarge)
                    Text("Nilai perkiraan.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("Berapa porsi yang dimakan?", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FilledTonalIconButton(onClick = { if (setengah > 1) setengah-- }, modifier = Modifier.size(64.dp)) {
                    Icon(Icons.Filled.Remove, contentDescription = "Kurangi setengah porsi")
                }
                Text("${formatGram(porsi)} porsi", style = MaterialTheme.typography.headlineSmall)
                FilledTonalIconButton(onClick = { if (setengah < 20) setengah++ }, modifier = Modifier.size(64.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah setengah porsi")
                }
            }
            Text("Total: ${formatGram(total)} g karbohidrat", style = MaterialTheme.typography.titleLarge)
            // K-27: satu entri paling banyak 1000 g.
            val totalSah = AturanBatas.gramEntriSah(total)
            if (!totalSah) {
                Text("Total lebih dari ${formatGram(AturanBatas.MAKS_GRAM)} g. Kurangi jumlah porsi.", color = Merah)
            }
            TombolUtama("Simpan", enabled = !menyimpan && totalSah, onClick = {
                menyimpan = true
                scope.launch {
                    asupan.catatAsupan(menu.nama, total, SumberInput.MENU)
                    tersimpan()
                }
            })
        }
    }
}
