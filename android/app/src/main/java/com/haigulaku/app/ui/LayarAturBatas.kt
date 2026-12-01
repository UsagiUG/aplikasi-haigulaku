package com.haigulaku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.layanan.AturanBatas
import com.haigulaku.app.layanan.LayananAsupan
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun LayarAturBatas(layanan: LayananAsupan, selesai: () -> Unit) {
    var jenis by remember { mutableStateOf(JenisBatas.STANDAR) }
    var gram by remember { mutableStateOf("") }
    var salah by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Isi awal dari pengaturan yang tersimpan.
    LaunchedEffect(Unit) {
        val p = layanan.pengaturan().first()
        if (p != null) {
            jenis = p.jenisBatas
            gram = p.nilaiKustomG?.let { AturanBatas.formatGram(it) } ?: ""
        }
    }

    Scaffold(topBar = { BilahAtas("Batas harian", kembali = selesai) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PilihanBatas(
                "Standar (${AturanBatas.formatGram(AturanBatas.BATAS_STANDAR_G)} g per hari)",
                jenis == JenisBatas.STANDAR,
            ) { jenis = JenisBatas.STANDAR; salah = null }
            PilihanBatas("Kustom (angka sendiri)", jenis == JenisBatas.KUSTOM) { jenis = JenisBatas.KUSTOM }
            if (jenis == JenisBatas.KUSTOM) {
                OutlinedTextField(
                    value = gram,
                    onValueChange = { gram = it.take(7); salah = null },
                    label = { Text("Batas karbohidrat per hari (gram)") },
                    singleLine = true,
                    isError = salah != null,
                    supportingText = { salah?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text("Tanyakan batas yang sesuai kepada dokter atau ahli gizi.", style = MaterialTheme.typography.bodyMedium)
            TombolUtama("Simpan", onClick = {
                if (jenis == JenisBatas.STANDAR) {
                    scope.launch { layanan.aturBatas(JenisBatas.STANDAR, null); selesai() }
                } else {
                    val nilai = AturanBatas.bacaGramBatas(gram)
                    if (nilai == null) salah = "Isi angka lebih dari 0, paling banyak 1000"
                    else scope.launch { layanan.aturBatas(JenisBatas.KUSTOM, nilai); selesai() }
                }
            })
        }
    }
}

@Composable
private fun PilihanBatas(teks: String, terpilih: Boolean, pilih: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(terpilih, onClick = pilih, role = Role.RadioButton).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = terpilih, onClick = null)
        Text(teks, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}
