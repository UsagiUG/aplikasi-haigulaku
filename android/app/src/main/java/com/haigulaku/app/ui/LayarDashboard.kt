package com.haigulaku.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.haigulaku.app.BuildConfig
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.layanan.AturanBatas.formatGram
import com.haigulaku.app.layanan.LayananAsupan
import java.util.Locale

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

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Hijau)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Logo HaiGulaku",
                        tint = Hijau,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "HaiGulaku",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pantau Gula Harian Nusantara",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            val r = ringkasan
            if (r == null) {
                Text("Memuat…", color = AbuTeks)
            } else {
                Text(
                    text = tanggalPanjang(r.tanggal),
                    fontSize = 13.sp,
                    color = AbuTeks,
                    fontWeight = FontWeight.Medium
                )

                // Kartu Ringkasan Konsumsi Hari Ini
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AbuBorder, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "TOTAL KONSUMSI HARI INI",
                                    fontSize = 11.sp,
                                    color = AbuTeks,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = formatGram(r.totalG),
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Black,
                                        color = GelapKontras
                                    )
                                    Text(
                                        text = " / ${formatGram(r.batasG)} gram",
                                        fontSize = 14.sp,
                                        color = AbuTeks,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (r.melebihi) MerahMuda else HijauMuda,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (r.melebihi) "Melebihi" else "Aman",
                                    color = if (r.melebihi) Merah else Hijau,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val rasio = (r.totalG / r.batasG).toFloat().coerceIn(0f, 1f)
                        val persen = (rasio * 100).toInt()
                        val warnaProgress = when {
                            r.melebihi -> Merah
                            rasio >= 0.75f -> Color(0xFFF59E0B)
                            else -> Hijau
                        }

                        LinearProgressIndicator(
                            progress = { rasio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = warnaProgress,
                            trackColor = AbuBorder,
                            strokeCap = StrokeCap.Round,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val teksSisa = if (r.melebihi) {
                                "Lebih: ${formatGram(-r.sisaG)}g"
                            } else {
                                "Sisa Kuota: ${formatGram(r.sisaG)}g"
                            }
                            Text(
                                text = teksSisa,
                                fontSize = 11.sp,
                                color = if (r.melebihi) Merah else AbuTeks,
                                fontWeight = if (r.melebihi) FontWeight.Bold else FontWeight.Normal
                            )
                            val jenis = if (r.jenisBatas == JenisBatas.STANDAR) "Standar" else "Kustom"
                            Text(
                                text = "$persen% Terpakai ($jenis)",
                                fontSize = 11.sp,
                                color = AbuTeks
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Kotak Analogi Takaran Sederhana (1 Sdm ≈ 15 gram)
                        val setaraSdm = String.format(Locale.US, "%.1f", r.totalG / 15.0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFEFBF0), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFFF59E0B), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sdm",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Analogi Takaran Sederhana:",
                                    fontSize = 11.sp,
                                    color = Color(0xFF78350F)
                                )
                                Row {
                                    Text(
                                        text = "Setara ± ",
                                        fontSize = 13.sp,
                                        color = Color(0xFF78350F)
                                    )
                                    Text(
                                        text = "$setaraSdm Sendok Makan",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF78350F)
                                    )
                                }
                            }
                        }
                    }
                }

                // Tombol Aksi Utama: Input Manual
                Button(
                    onClick = keInputManual,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Hijau),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tambah Asupan Manual",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Menu Cepat Baris 1 (Cari Menu & Scan Barcode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TombolMenuCepat(
                        judul = "Cari Menu",
                        ikon = Icons.Default.Search,
                        onClick = keCariMenu,
                        modifier = Modifier.weight(1f)
                    )
                    TombolMenuCepat(
                        judul = "Scan Barcode",
                        ikon = Icons.AutoMirrored.Filled.List,
                        onClick = keScanBarcode,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Menu Cepat Baris 2 (Scan Label Gizi & Atur Batas)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TombolMenuCepat(
                        judul = "Scan Label Gizi",
                        ikon = Icons.Default.Add,
                        onClick = keScanLabel,
                        modifier = Modifier.weight(1f)
                    )
                    TombolMenuCepat(
                        judul = "Atur Batas",
                        ikon = Icons.Default.Settings,
                        onClick = keAturBatas,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Header & Tombol Lihat Riwayat Konsumsi Hari Ini
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Hijau,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Riwayat Konsumsi Hari Ini",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GelapKontras
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${r.entri.size} Entri",
                            fontSize = 11.sp,
                            color = AbuTeks,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                OutlinedButton(
                    onClick = keHistori,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = Hijau
                    )
                ) {
                    Text(
                        text = "Lihat Detail Semua Histori (${r.entri.size} Catatan)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Versi ${BuildConfig.VERSION_NAME} · ${BuildConfig.GIT_HASH} · ${BuildConfig.WAKTU_BUILD}",
                style = MaterialTheme.typography.bodySmall,
                color = AbuTeks,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TombolMenuCepat(
    judul: String,
    ikon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.border(1.dp, AbuBorder, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(HijauMuda, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ikon,
                    contentDescription = judul,
                    tint = Hijau,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = judul,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = GelapKontras
            )
        }
    }
}