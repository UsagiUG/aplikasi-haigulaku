package com.haigulaku.app.layanan

import com.haigulaku.app.data.DataGiziSementara
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Hasil membaca label gizi lewat server. */
sealed interface HasilOcr {
    data class Berhasil(val gizi: DataGiziSementara) : HasilOcr
    /** Karbohidrat tidak terbaca. [saran] dari server bila ada (K-22). */
    data class TidakTerbaca(val saran: String?) : HasilOcr
    /** Tidak ada internet atau server tidak bisa dihubungi. */
    data object GagalJaringan : HasilOcr
    /** Sesi login tidak berlaku (401). */
    data object PerluLogin : HasilOcr
    data class GagalServer(val pesan: String) : HasilOcr
}

/** Hasil mencari produk berdasarkan barcode di Open Food Facts. */
sealed interface HasilBarcode {
    data class Ditemukan(val gizi: DataGiziSementara) : HasilBarcode
    /** Produk tidak ada, atau tidak punya data karbohidrat: lanjut ke OCR. */
    data object TidakDitemukan : HasilBarcode
    /** Database produk tidak merespons atau error: tetap lanjut ke OCR, tetapi pesannya berbeda. */
    data object DatabaseTidakMerespons : HasilBarcode
    data object GagalJaringan : HasilBarcode
}

/**
 * Produk dari barcode (OFF) dan label gizi (OCR lewat server).
 * OCR tidak berjalan di perangkat (bagian 2 spec).
 */
class LayananProduk(
    private val alamatServer: String,
    /** Mengambil token login untuk server; null bila belum login (tahap login belum dibuat). */
    private val ambilToken: suspend () -> String? = { null },
    /** Tempat ping /health berjalan; tidak ikut dibatalkan saat layar ditutup. */
    private val cakupan: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val jam: () -> Long = System::currentTimeMillis,
    private val ping: (String) -> Unit = ::getHealth,
) {
    @Volatile private var pingTerakhirMs: Long? = null

    /**
     * Membangunkan server OCR saat layar scan barcode atau scan label gizi dibuka (K-25), supaya
     * server sudah siap saat foto dikirim. Tidak ditunggu dan hasilnya diabaikan. Paling sering
     * sekali per [JEDA_PING_MS], supaya pindah dari layar barcode ke layar OCR tidak ping dua kali.
     */
    fun bangunkanServer() {
        if (alamatServer.isBlank()) return
        val sekarang = jam()
        val terakhir = pingTerakhirMs
        if (terakhir != null && sekarang - terakhir < JEDA_PING_MS) return
        pingTerakhirMs = sekarang
        cakupan.launch {
            try {
                ping(alamatServer.trimEnd('/') + "/health")
            } catch (e: Exception) {
                // Diabaikan: server tetap dihubungi lagi saat foto dikirim.
            }
        }
    }

    suspend fun bacaLabelGizi(jpeg: ByteArray): HasilOcr = withContext(Dispatchers.IO) {
        if (alamatServer.isBlank()) return@withContext HasilOcr.GagalServer("Alamat server belum diatur")
        try {
            val sambungan = (URL(alamatServer.trimEnd('/') + "/ocr").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("Content-Type", "image/jpeg")
                ambilToken()?.let { setRequestProperty("Authorization", "Bearer $it") }
                setFixedLengthStreamingMode(jpeg.size)
            }
            try {
                sambungan.outputStream.use { it.write(jpeg) }
                val kode = sambungan.responseCode
                when {
                    kode == 401 -> HasilOcr.PerluLogin
                    kode in 200..299 -> bacaBalasanOcr(sambungan.inputStream.bufferedReader().use { it.readText() })
                    kode == 413 -> HasilOcr.GagalServer("Foto terlalu besar")
                    else -> HasilOcr.GagalServer("Server sedang bermasalah (kode $kode)")
                }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: IOException) {
            HasilOcr.GagalJaringan
        }
    }

    /** Cari produk di Open Food Facts (dipanggil langsung oleh aplikasi, bagian 2 spec). */
    suspend fun cariBarcode(kode: String): HasilBarcode = withContext(Dispatchers.IO) {
        if (!kode.all { it.isDigit() } || kode.length !in 8..14) return@withContext HasilBarcode.TidakDitemukan
        try {
            val url = URL("https://world.openfoodfacts.org/api/v2/product/$kode.json?fields=product_name,serving_size,nutriments")
            val sambungan = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                // OFF meminta User-Agent yang menyebut nama aplikasi.
                setRequestProperty("User-Agent", "HaiGulaKu/0.1 (tugas kuliah, Android)")
            }
            try {
                when (sambungan.responseCode) {
                    404 -> HasilBarcode.TidakDitemukan
                    in 200..299 -> bacaBalasanOff(sambungan.inputStream.bufferedReader().use { it.readText() })
                    // OFF tidak merespons dengan benar: lanjut ke OCR (bagian 4 spec).
                    else -> HasilBarcode.DatabaseTidakMerespons
                }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: org.json.JSONException) {
            HasilBarcode.DatabaseTidakMerespons
        } catch (e: java.net.SocketTimeoutException) {
            HasilBarcode.DatabaseTidakMerespons // OFF tidak merespons: lanjut ke OCR
        } catch (e: IOException) {
            HasilBarcode.GagalJaringan
        }
    }

    companion object {
        /** Jeda paling pendek antara dua ping /health. */
        const val JEDA_PING_MS = 60_000L

        /** GET /health dengan batas waktu pendek. Isi balasan tidak dibaca. */
        private fun getHealth(url: String) {
            val s = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
            }
            try {
                s.responseCode
            } finally {
                s.disconnect()
            }
        }

        /** Mengubah balasan OFF menjadi [HasilBarcode]. Utamakan nilai per sajian, lalu per 100 g. */
        fun bacaBalasanOff(json: String): HasilBarcode {
            val o = JSONObject(json)
            if (o.optInt("status", 0) != 1) return HasilBarcode.TidakDitemukan
            val p = o.optJSONObject("product") ?: return HasilBarcode.TidakDitemukan
            val n = p.optJSONObject("nutriments") ?: return HasilBarcode.TidakDitemukan
            val nama = p.optString("product_name").trim().takeIf { it.isNotEmpty() }
            val perSajian = n.optDouble("carbohydrates_serving", Double.NaN)
            val takaran = p.optString("serving_size").trim().takeIf { it.isNotEmpty() }
            if (!perSajian.isNaN() && perSajian >= 0 && takaran != null) {
                return HasilBarcode.Ditemukan(DataGiziSementara(nama, perSajian, takaran))
            }
            val per100 = n.optDouble("carbohydrates_100g", Double.NaN)
            if (!per100.isNaN() && per100 >= 0) {
                return HasilBarcode.Ditemukan(DataGiziSementara(nama, per100, "100 g"))
            }
            return HasilBarcode.TidakDitemukan
        }

        /** Mengubah balasan JSON server /ocr menjadi [HasilOcr]. Dipisah supaya bisa diuji. */
        fun bacaBalasanOcr(json: String): HasilOcr {
            val o = JSONObject(json)
            val saran = o.optString("saran").takeIf { it.isNotBlank() && it != "null" }
            val gizi = o.optJSONObject("gizi") ?: return HasilOcr.TidakTerbaca(saran)
            val karbo = gizi.optJSONObject("karbohidrat_total") ?: return HasilOcr.TidakTerbaca(saran)
            val nilai = karbo.optDouble("nilai", Double.NaN)
            if (nilai.isNaN() || nilai < 0) return HasilOcr.TidakTerbaca(saran)
            val takaran = gizi.optJSONObject("takaran_saji")?.let { t ->
                val n = t.optDouble("nilai", Double.NaN)
                if (n.isNaN()) null else AturanBatas.formatGram(n) + " " + t.optString("satuan", "g")
            }
            val sajian = gizi.optJSONObject("sajian_per_kemasan")?.optDouble("nilai", Double.NaN)?.takeIf { !it.isNaN() }
            return HasilOcr.Berhasil(
                DataGiziSementara(
                    namaProduk = null,
                    karbohidratG = nilai,
                    ukuranPorsi = takaran,
                    sajianPerKemasan = sajian,
                    kurangDari = karbo.optBoolean("kurang_dari", false),
                )
            )
        }
    }
}
