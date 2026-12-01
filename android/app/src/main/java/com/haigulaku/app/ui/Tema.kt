package com.haigulaku.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palet Warna Utama HaiGulaku (Emerald & Vault Theme)
val Hijau = Color(0xFF058A5E)            // Primary Emerald (Header, Tombol Utama, Ikon)
val HijauGelap = Color(0xFF046C4A)       // Aksen Hover / Border Gelap
val HijauMuda = Color(0xFFE6F6F0)        // Soft Mint (Kartu Persetujuan UU PDP & Badge)
val GelapKontras = Color(0xFF0F172A)     // Dark Slate (Kotak Scan Barcode & Audit Trail)
val AbuBorder = Color(0xFFE2E8F0)        // Garis Tepi Kartu & Input Field
val AbuTeks = Color(0xFF64748B)          // Subjudul & Keterangan Sekunder
val Merah = Color(0xFFDC2626)            // Tombol Hapus Akun / Peringatan
val MerahMuda = Color(0xFFFEF2F2)        // Latar Lembut Tombol Hapus

private val warna = lightColorScheme(
    primary = Hijau,
    onPrimary = Color.White,
    primaryContainer = HijauMuda,
    onPrimaryContainer = HijauGelap,
    secondary = GelapKontras,
    onSecondary = Color.White,
    error = Merah,
    errorContainer = MerahMuda,
    onErrorContainer = Merah,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = AbuTeks,
    outline = AbuBorder,
)

private val huruf = Typography(
    displayMedium = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun TemaHaiGulaKu(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = warna, typography = huruf, content = content)
}