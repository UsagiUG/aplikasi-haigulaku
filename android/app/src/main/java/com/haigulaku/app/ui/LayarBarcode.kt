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
import kotlinx.coroutines.delay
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
    keManual: () -> Unit,
    tersimpan: () -> Unit,
    kembali: () -> Unit,
) {
    var tahap by remember { mutableStateOf<TahapBarcode>(TahapBarcode.Memindai) }
    val scope = rememberCoroutineScope()
    // Bangunkan server OCR tanpa menunggu: bila barcode tidak ditemukan, foto label gizi dikirim ke sana (K-25).
    LaunchedEffect(Unit) { produk.bangunkanServer() }

    fun cari(kode: String) {
        tahap = TahapBarcode.Mencari(kode)
        scope.launch { tahap = TahapBarcode.Hasil(kode, produk.cariBarcode(kode)) }
    }

    Scaffold(topBar = { BilahAtas("Scan barcode", kembali = kembali) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val t = tahap) {
                TahapBarcode.Memindai -> PemindaiBarcode(onKode = ::cari, keOcr = keOcr, keManual = keManual)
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
                        catatan = "Barcode: ${t.kode}",
                    )
                    // Produk tidak ditemukan atau database gagal: lanjut ke OCR (bagian 4 spec).
                    // Pengguna diberi tahu dulu, dan scan label gizi menjadi pilihan utama.
                    HasilBarcode.TidakDitemukan -> PilihanLanjut(
                        "Data produk belum tersedia",
                        "Barcode ${t.kode} terbaca, tetapi data gizi produk ini belum ada di database produk. " +
                            "Kamu bisa memotret tabel Informasi Nilai Gizi di kemasannya.",
                        keOcr = keOcr,
                        scanUlang = { tahap = TahapBarcode.Memindai },
                        keManual = keManual,
                    )
                    HasilBarcode.DatabaseTidakMerespons -> PilihanLanjut(
                        "Database produk tidak merespons",
                        "Barcode ${t.kode} terbaca, tetapi database produk sedang tidak bisa dihubungi. " +
                            "Kamu bisa memotret tabel Informasi Nilai Gizi di kemasannya.",
                        keOcr = keOcr,
                        scanUlang = { tahap = TahapBarcode.Memindai },
                        keManual = keManual,
                    )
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
private fun PemindaiBarcode(onKode: (String) -> Unit, keOcr: () -> Unit, keManual: () -> Unit) {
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
                // Hanya barcode panjang (13 dan 12 digit). Barcode pendek (EAN-8, UPC-E) dimatikan:
                // potongan barcode EAN-13 yang tertutup sebagian bisa terbaca sebagai barcode pendek
                // yang sah (contoh uji: 8888166989399 terbaca 18821026).
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_UPC_A)
                .build()
        )
        val pelaksana = Executors.newSingleThreadExecutor()
        var selesai = false
        // Barcode yang tertutup sebagian bisa salah baca. Kode baru diterima setelah
        // terbaca sama beberapa kali berturut-turut.
        val penyaring = PenyaringBarcode()
        val analisis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analisis.setAnalyzer(pelaksana) { proxy ->
            val media = proxy.image
            if (media == null || selesai) { proxy.close(); return@setAnalyzer }
            pemindai.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                .addOnSuccessListener { daftar ->
                    val kode = penyaring.terima(daftar.firstNotNullOfOrNull { it.rawValue })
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

    // Bila barcode belum terbaca setelah beberapa detik, beri petunjuk dan pilihan lain.
    var lama by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(10_000); lama = true }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())
        if (lama) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC000000)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Barcode belum terbaca. Pastikan barcode utuh, tidak terlipat, dan cukup terang.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                )
                TombolUtama("Scan label gizi saja", keOcr)
                TombolKedua("Input manual", keManual)
            }
        }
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

@Composable
private fun PilihanLanjut(
    judul: String,
    isi: String,
    keOcr: () -> Unit,
    scanUlang: () -> Unit,
    keManual: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(judul, style = MaterialTheme.typography.headlineSmall)
        Text(isi, style = MaterialTheme.typography.bodyLarge)
        TombolUtama("Scan label gizi", keOcr)
        TombolKedua("Scan barcode lain", scanUlang)
        TombolKedua("Input manual", keManual)
    }
}

/**
 * Menerima kode barcode hanya bila terbaca sama [kaliBerturut] kali berturut-turut.
 * Mencegah salah baca saat barcode baru terlihat sebagian.
 */
class PenyaringBarcode(private val kaliBerturut: Int = 3) {
    private var terakhir: String? = null
    private var jumlah = 0

    /** Masukkan hasil satu frame (null bila tidak ada barcode). Mengembalikan kode bila sudah pasti. */
    fun terima(kode: String?): String? {
        if (kode == null) return null // frame tanpa barcode tidak memutus hitungan
        if (kode == terakhir) jumlah++ else { terakhir = kode; jumlah = 1 }
        return if (jumlah >= kaliBerturut) kode else null
    }
}
