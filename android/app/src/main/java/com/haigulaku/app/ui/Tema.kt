package com.haigulaku.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Hijau = Color(0xFF2E7D32)
val Merah = Color(0xFFC62828)

private val warna = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    error = Merah,
    errorContainer = Color(0xFFFFDAD6),
    background = Color(0xFFFAFAFA),
    surface = Color.White,
)

// Huruf sedikit lebih besar dari bawaan, karena pengguna termasuk lansia.
private val huruf = Typography(
    displayMedium = TextStyle(fontSize = 52.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 19.sp),
    bodyMedium = TextStyle(fontSize = 17.sp),
    labelLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun TemaHaiGulaKu(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = warna, typography = huruf, content = content)
}
