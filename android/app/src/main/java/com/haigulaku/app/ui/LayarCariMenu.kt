package com.haigulaku.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.haigulaku.app.data.Menu
import com.haigulaku.app.layanan.AturanBatas.formatGram
import com.haigulaku.app.layanan.LayananMenu

@Composable
fun LayarCariMenu(layanan: LayananMenu, pilih: (Menu) -> Unit, kembali: () -> Unit) {
    var kueri by rememberSaveable { mutableStateOf("") }
    val hasil = remember(kueri) { layanan.cariMenu(kueri) }

    Scaffold(topBar = { BilahAtas("Cari menu", kembali = kembali) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = kueri,
                onValueChange = { kueri = it.take(40) },
                label = { Text("Nama makanan") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            if (hasil.isEmpty()) {
                Text(
                    "Menu tidak ditemukan. Coba kata lain, atau pakai input manual.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp),
                )
            }
            LazyColumn {
                items(hasil, key = { it.id }) { m ->
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable { pilih(m) },
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(m.nama, style = MaterialTheme.typography.titleMedium)
                            Text(m.keterangan, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${formatGram(m.karbohidratG)} g per ${m.ukuranPorsi}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
