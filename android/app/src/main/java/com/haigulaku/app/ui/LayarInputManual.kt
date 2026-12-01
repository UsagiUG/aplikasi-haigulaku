package com.haigulaku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.AturanBatas
import com.haigulaku.app.layanan.LayananAsupan
import kotlinx.coroutines.launch

@Composable
fun LayarInputManual(layanan: LayananAsupan, selesai: () -> Unit) {
    var nama by remember { mutableStateOf("") }
    var gram by remember { mutableStateOf("") }
    var salah by remember { mutableStateOf<String?>(null) }
    var menyimpan by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(topBar = { BilahAtas("Input manual", kembali = selesai) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it.take(60) },
                label = { Text("Nama makanan (boleh kosong)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = gram,
                onValueChange = { gram = it.take(7); salah = null },
                label = { Text("Karbohidrat (gram)") },
                singleLine = true,
                isError = salah != null,
                supportingText = { salah?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Lihat \"Karbohidrat total\" pada label gizi, dikali jumlah sajian yang dimakan.", style = MaterialTheme.typography.bodyMedium)
            TombolUtama("Simpan", enabled = !menyimpan, onClick = {
                // K-27: 0 sampai 1000 g. Entri 0 g boleh dicatat, tidak mengubah total harian.
                val nilai = AturanBatas.bacaGramEntri(gram)
                if (nilai == null) {
                    salah = "Isi angka 0 sampai 1000"
                } else {
                    menyimpan = true
                    scope.launch {
                        layanan.catatAsupan(nama, nilai, SumberInput.MANUAL)
                        selesai()
                    }
                }
            })
        }
    }
}
