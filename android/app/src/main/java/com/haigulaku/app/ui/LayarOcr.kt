package com.haigulaku.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.haigulaku.app.data.DataGiziSementara
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.AturanBatas.formatGram
import com.haigulaku.app.layanan.HasilOcr
import com.haigulaku.app.layanan.LayananAsupan
import com.haigulaku.app.layanan.LayananProduk
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

private sealed interface TahapOcr {
    data object Kamera : TahapOcr
    data object Membaca : TahapOcr
    data class Hasil(val hasil: HasilOcr) : TahapOcr
}

/** Scan label gizi: kamera dengan bingkai panduan (K-22), kirim ke server, lalu konfirmasi. */
@Composable
fun LayarOcr(
    produk: LayananProduk,
    asupan: LayananAsupan,
    tersimpan: () -> Unit,
    kembali: () -> Unit,
    pesanAwal: String? = null,
) {
    var tahap by remember { mutableStateOf<TahapOcr>(TahapOcr.Kamera) }
    var fotoTerakhir by remember { mutableStateOf<ByteArray?>(null) }
    val scope = rememberCoroutineScope()

    fun kirim(jpeg: ByteArray) {
        fotoTerakhir = jpeg
        tahap = TahapOcr.Membaca
        scope.launch { tahap = TahapOcr.Hasil(produk.bacaLabelGizi(jpeg)) }
    }

    Scaffold(topBar = { BilahAtas("Scan label gizi", kembali = kembali) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val t = tahap) {
                TahapOcr.Kamera -> KameraDenganBingkai(pesanAwal, onFoto = ::kirim)
                TahapOcr.Membaca -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(Modifier.size(64.dp))
                    Text("Membaca label gizi…", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                }
                is TahapOcr.Hasil -> when (val h = t.hasil) {
                    is HasilOcr.Berhasil -> KonfirmasiGizi(
                        h.gizi,
                        satuan = "sajian",
                        simpan = { nama, total ->
                            scope.launch { asupan.catatAsupan(nama, total, SumberInput.OCR); tersimpan() }
                        },
                        fotoUlang = { tahap = TahapOcr.Kamera },
                        kembaliKeBeranda = tersimpan,
                    )
                    is HasilOcr.TidakTerbaca -> PesanGagal(
                        "Karbohidrat tidak terbaca.",
                        h.saran ?: "Pastikan tabel Informasi Nilai Gizi memenuhi bingkai, lurus, dan terang.",
                        fotoUlang = { tahap = TahapOcr.Kamera },
                    )
                    HasilOcr.GagalJaringan -> PesanGagal(
                        "Tidak bisa terhubung ke server.",
                        "Periksa internet, lalu coba lagi.",
                        fotoUlang = { tahap = TahapOcr.Kamera },
                        cobaLagi = fotoTerakhir?.let { f -> { kirim(f) } },
                    )
                    HasilOcr.PerluLogin -> PesanGagal(
                        "Perlu login.",
                        "Scan label gizi hanya bisa dipakai setelah login dengan akun Google.",
                        fotoUlang = { tahap = TahapOcr.Kamera },
                    )
                    is HasilOcr.GagalServer -> PesanGagal(
                        "Label gizi belum bisa dibaca.",
                        h.pesan,
                        fotoUlang = { tahap = TahapOcr.Kamera },
                        cobaLagi = fotoTerakhir?.let { f -> { kirim(f) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun KameraDenganBingkai(pesanAwal: String?, onFoto: (ByteArray) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var izin by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { izin = it }
    if (!izin) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Aplikasi perlu izin kamera untuk memotret label gizi.", style = MaterialTheme.typography.bodyLarge)
            TombolUtama("Izinkan kamera", { minta.launch(Manifest.permission.CAMERA) })
        }
        return
    }

    val ambilFoto = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    var memotret by remember { mutableStateOf(false) }
    var salah by remember { mutableStateOf<String?>(null) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, ambilFoto)
        }, ContextCompat.getMainExecutor(context))
        onDispose { runCatching { future.get().unbindAll() } }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())
        BingkaiPanduan(Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0x99000000)).padding(12.dp),
        ) {
            Text(
                "Isi bingkai dengan tabel Informasi Nilai Gizi",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            pesanAwal?.let {
                Text(it, color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Text(
                "Foto dari dekat, lurus, dan terang",
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp)) {
            salah?.let { Text(it, color = Color.White, modifier = Modifier.background(Merah).padding(8.dp)) }
            TombolUtama(if (memotret) "Memotret…" else "Ambil foto", enabled = !memotret, onClick = {
                memotret = true
                salah = null
                ambilFoto.takePicture(ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val jpeg = try { keJpeg(image) } finally { image.close() }
                        memotret = false
                        onFoto(jpeg)
                    }

                    override fun onError(e: ImageCaptureException) {
                        memotret = false
                        salah = "Gagal memotret, coba lagi."
                    }
                })
            })
        }
    }
}

/** Bingkai panduan statis (K-22): area di luar bingkai digelapkan. Hanya petunjuk visual. */
@Composable
private fun BingkaiPanduan(modifier: Modifier) {
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val lebar = size.width * 0.86f
        val tinggi = (lebar * 1.3f).coerceAtMost(size.height * 0.62f)
        val kiri = (size.width - lebar) / 2
        val atas = (size.height - tinggi) / 2
        val sudut = CornerRadius(24.dp.toPx())
        drawRect(Color(0x88000000))
        drawRoundRect(Color.Transparent, Offset(kiri, atas), Size(lebar, tinggi), sudut, blendMode = BlendMode.Clear)
        drawRoundRect(Color.White, Offset(kiri, atas), Size(lebar, tinggi), sudut, style = Stroke(4.dp.toPx()))
    }
}

/** Foto diputar sesuai orientasi, diperkecil ke sisi terpanjang 2000 px, lalu JPEG (sekitar 1 MB, batas server 6 MB). */
private fun keJpeg(image: ImageProxy): ByteArray {
    var bmp = image.toBitmap()
    val putar = image.imageInfo.rotationDegrees
    val skala = minOf(1f, 2000f / maxOf(bmp.width, bmp.height))
    if (putar != 0 || skala < 1f) {
        val m = Matrix().apply { postRotate(putar.toFloat()); postScale(skala, skala) }
        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }
    return ByteArrayOutputStream().use { out ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
        out.toByteArray()
    }
}

@Composable
private fun PesanGagal(judul: String, isi: String, fotoUlang: () -> Unit, cobaLagi: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(judul, style = MaterialTheme.typography.headlineSmall, color = Merah)
        Text(isi, style = MaterialTheme.typography.bodyLarge)
        cobaLagi?.let { TombolUtama("Coba kirim lagi", it) }
        if (cobaLagi == null) TombolUtama("Foto ulang", fotoUlang) else TombolKedua("Foto ulang", fotoUlang)
    }
}

/**
 * Konfirmasi data gizi dari OCR atau barcode: hasil dan jumlah dikonfirmasi sekaligus (bagian 4 spec).
 */
@Composable
fun KonfirmasiGizi(
    gizi: DataGiziSementara,
    satuan: String,
    simpan: (String?, Double) -> Unit,
    fotoUlang: () -> Unit,
    teksUlang: String = "Salah, foto ulang",
    /** Keterangan tambahan di kartu, mis. nomor barcode supaya pengguna bisa mencocokkan. */
    catatan: String? = null,
    /** Dipanggil saat produk 0 g karbohidrat dan pengguna memilih kembali. */
    kembaliKeBeranda: () -> Unit = {},
) {
    var nama by remember { mutableStateOf(gizi.namaProduk ?: "") }
    var setengah by remember { mutableStateOf(2) }
    var menyimpan by remember { mutableStateOf(false) }
    val sajian = setengah / 2.0
    val total = gizi.karbohidratG * sajian

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Periksa data gizi", style = MaterialTheme.typography.headlineSmall)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                val kurang = if (gizi.kurangDari) "kurang dari " else ""
                Text("Karbohidrat total: $kurang${formatGram(gizi.karbohidratG)} g per $satuan", style = MaterialTheme.typography.bodyLarge)
                // Takaran saji hanya keterangan; total dihitung dari karbohidrat per sajian x jumlah sajian.
                Text(
                    if (gizi.ukuranPorsi != null) "1 $satuan = ${gizi.ukuranPorsi}"
                    else "Takaran saji tidak terbaca (tidak memengaruhi hitungan)",
                    style = MaterialTheme.typography.bodyLarge,
                )
                gizi.sajianPerKemasan?.let { Text("Sajian per kemasan: ${formatGram(it)}", style = MaterialTheme.typography.bodyLarge) }
                catatan?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        if (gizi.karbohidratG <= 0.0) {
            // Mis. air mineral: tidak ada yang perlu dicatat. Total harian tidak berubah.
            Text(
                "Produk ini tidak mengandung karbohidrat, jadi tidak perlu dicatat.",
                style = MaterialTheme.typography.titleMedium,
                color = Hijau,
            )
            TombolUtama("Kembali ke beranda", kembaliKeBeranda)
            TombolKedua(teksUlang, fotoUlang)
            return@Column
        }
        OutlinedTextField(
            value = nama,
            onValueChange = { nama = it.take(60) },
            label = { Text("Nama produk (boleh kosong)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Berapa $satuan yang dimakan?", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledTonalIconButton(onClick = { if (setengah > 1) setengah-- }, modifier = Modifier.size(64.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = "Kurangi setengah sajian")
            }
            Text("${formatGram(sajian)} $satuan", style = MaterialTheme.typography.headlineSmall)
            FilledTonalIconButton(onClick = { if (setengah < 40) setengah++ }, modifier = Modifier.size(64.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah setengah sajian")
            }
        }
        Text("Total: ${formatGram(total)} g karbohidrat", style = MaterialTheme.typography.titleLarge)
        TombolUtama("Benar, simpan", enabled = !menyimpan, onClick = {
            menyimpan = true
            simpan(nama, total)
        })
        TombolKedua(teksUlang, fotoUlang)
    }
}
