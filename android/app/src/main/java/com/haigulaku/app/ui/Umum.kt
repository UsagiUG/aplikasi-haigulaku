package com.haigulaku.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatTanggal = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
fun tanggalPanjang(tanggal: LocalDate): String = formatTanggal.format(tanggal)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BilahAtas(judul: String, kembali: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(judul) },
        navigationIcon = {
            if (kembali != null) {
                IconButton(onClick = kembali) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
        },
    )
}

/** Tombol besar (tinggi minimal 56 dp) supaya mudah ditekan. */
@Composable
fun TombolUtama(teks: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(teks)
    }
}

@Composable
fun TombolKedua(teks: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(teks)
    }
}
