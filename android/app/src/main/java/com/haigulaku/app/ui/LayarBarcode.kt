package com.haigulaku.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.haigulaku.app.data.SumberInput
import com.haigulaku.app.layanan.HasilBarcode
import com.haigulaku.app.layanan.LayananAsupan
import com.haigulaku.app.layanan.LayananProduk
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private sealed interface TahapBarcode {
    data object Memindai : TahapBarcode
    data class Mencari(val kode: String) : TahapBarcode
    data class Hasil(val kode: String, val hasil: HasilBarcode) : TahapBarcode
}

/** Scan barcode: baca kode di HP (ML Kit), cari di Open Food Facts; bila tidak ada, lanjut ke OCR. */
@Composable
fun LayarBarcode(
    produk: LayananProduk,
    asupan: LayananAsupan,
    keOcr: () -> Unit,
    tersimpan: () -> Unit,
    kembali: () -> Unit,
) {
    var tahap by remember { mutableStateOf<TahapBarcode>(TahapBarcode.Memindai) }
    val scope = rememberCoroutineScope()

    fun cari(kode: String) {
        tahap = TahapBarcode.Mencari(kode)
        scope.launch { tahap = TahapBarcode.Hasil(kode, produk.cariBarcode(kode)) }
    }

    Scaffold(topBar = { BilahAtas("Scan barcode", kembali = kembali) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val t = tahap) {
                TahapBarcode.Memindai -> PemindaiBarcode(onKode = ::cari)
                is TahapBarcode.Mencari -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(Modifier.size(64.dp))
                    Text("Mencari produk ${t.kode}…", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                }
                is TahapBarcode.Hasil -> when (val h = t.hasil) {
                    is HasilBarcode.Ditemukan -> KonfirmasiGizi(
                        h.gizi,
                        satuan = if (h.gizi.ukuranPorsi == "100 g") "porsi" else "sajian",
                        simpan = { nama, total ->
                            scope.launch { asupan.catatAsupan(nama, total, SumberInput.BARCODE); tersimpan() }
                        },
                        fotoUlang = { tahap = TahapBarcode.Memindai },
                        teksUlang = "Salah, scan ulang",
                    )
                    // Produk tidak ditemukan atau OFF gagal: lanjut ke OCR (bagian 4 spec).
                    HasilBarcode.TidakDitemukan -> LaunchedEffect(t.kode) { keOcr() }
                    HasilBarcode.GagalJaringan -> Column(
                        Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text("Tidak bisa terhubung ke internet.", style = MaterialTheme.typography.headlineSmall, color = Merah)
                        Text("Periksa internet, lalu coba lagi.", style = MaterialTheme.typography.bodyLarge)
                        TombolUtama("Coba lagi", { cari(t.kode) })
                        TombolKedua("Scan ulang", { tahap = TahapBarcode.Memindai })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun PemindaiBarcode(onKode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onKodeTerbaru by rememberUpdatedState(onKode)
    var izin by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { izin = it }
    if (!izin) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Aplikasi perlu izin kamera untuk membaca barcode.", style = MaterialTheme.typography.bodyLarge)
            TombolUtama("Izinkan kamera", { minta.launch(Manifest.permission.CAMERA) })
        }
        return
    }

    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(lifecycleOwner) {
        val pemindai = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build()
        )
        val pelaksana = Executors.newSingleThreadExecutor()
        var selesai = false
        val analisis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analisis.setAnalyzer(pelaksana) { proxy ->
            val media = proxy.image
            if (media == null || selesai) { proxy.close(); return@setAnalyzer }
            pemindai.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                .addOnSuccessListener { daftar ->
                    val kode = daftar.firstNotNullOfOrNull { it.rawValue }
                    if (kode != null && !selesai) {
                        selesai = true
                        ContextCompat.getMainExecutor(context).execute { onKodeTerbaru(kode) }
                    }
                }
                .addOnCompleteListener { proxy.close() }
        }
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analisis)
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { future.get().unbindAll() }
            pemindai.close()
            pelaksana.shutdown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val lebar = size.width * 0.8f
            val tinggi = lebar * 0.45f
            drawRect(
                Color.White,
                Offset((size.width - lebar) / 2, (size.height - tinggi) / 2),
                Size(lebar, tinggi),
                style = Stroke(4.dp.toPx()),
            )
        }
        Text(
            "Arahkan kamera ke barcode pada kemasan",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0x99000000)).padding(12.dp),
        )
    }
}
