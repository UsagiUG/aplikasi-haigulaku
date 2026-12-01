package com.haigulaku.app.layanan

import com.haigulaku.app.data.CatatanAsupan
import com.haigulaku.app.data.JenisBatas
import com.haigulaku.app.data.Pengaturan
import com.haigulaku.app.data.SumberInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.OffsetDateTime

sealed interface HasilKirim {
    /**
     * Server menerima permintaan. [diterima] dan [diabaikan] berisi id entri (kosong untuk pengaturan).
     * [pengaturanDiabaikan] true bila server sudah punya batas harian yang lebih baru.
     */
    data class Diterima(
        val diterima: Set<String>,
        val diabaikan: Set<String>,
        val pengaturanDiabaikan: Boolean = false,
    ) : HasilKirim
    /** 422: isian ditolak (mis. karbohidrat lebih dari 1000 g). Server tidak menolak karena jam HP (K-23). */
    data object Ditolak : HasilKirim
    /** Tidak ada internet, sesi tidak berlaku, atau server bermasalah: coba lagi nanti. */
    data object Gagal : HasilKirim
}

sealed interface HasilTarik {
    data class Halaman(val halaman: HalamanPerubahan) : HasilTarik
    /** 409: penanda tidak dikenal server (mis. database server pernah diganti). */
    data object PenandaTidakDikenal : HasilTarik
    data object Gagal : HasilTarik
}

/** Pemanggilan endpoint sinkronisasi di server (kontrak di K-20 dan HASIL.md spike-sync). */
interface KlienSinkronisasi {
    suspend fun kirimEntri(token: String, entri: List<CatatanAsupan>): HasilKirim
    suspend fun kirimPengaturan(token: String, pengaturan: Pengaturan): HasilKirim
    suspend fun ambilPerubahan(token: String, sejak: String): HasilTarik
}

class KlienHttpSinkronisasi(
    private val alamatServer: String,
    /** Jam HP, untuk dikirim_pada (K-23). */
    private val jam: () -> Long = System::currentTimeMillis,
) : KlienSinkronisasi {

    override suspend fun kirimEntri(token: String, entri: List<CatatanAsupan>): HasilKirim {
        val dikirimPada = jam()
        val body = JSONObject().put("entri", JSONArray(entri.map { entriKeJson(it, dikirimPada) })).toString()
        val (kode, teks) = minta("POST", "/sync/entri", token, body) ?: return HasilKirim.Gagal
        return when (kode) {
            in 200..299 -> bacaHasilKirimEntri(teks) ?: HasilKirim.Gagal
            422 -> HasilKirim.Ditolak
            else -> HasilKirim.Gagal
        }
    }

    override suspend fun kirimPengaturan(token: String, pengaturan: Pengaturan): HasilKirim {
        val (kode, teks) = minta("PUT", "/sync/pengaturan", token, pengaturanKeJson(pengaturan, jam()).toString())
            ?: return HasilKirim.Gagal
        return when (kode) {
            // "diterima" atau "diabaikan" (server punya versi lebih baru).
            in 200..299 -> HasilKirim.Diterima(emptySet(), emptySet(), pengaturanDiabaikan = statusDiabaikan(teks))
            422 -> HasilKirim.Ditolak
            else -> HasilKirim.Gagal
        }
    }

    override suspend fun ambilPerubahan(token: String, sejak: String): HasilTarik {
        val jalur = "/sync/perubahan?sejak=" + URLEncoder.encode(sejak, "UTF-8") + "&batas=$UKURAN_HALAMAN"
        val (kode, teks) = minta("GET", jalur, token, null) ?: return HasilTarik.Gagal
        return when (kode) {
            in 200..299 -> bacaHalaman(teks)?.let { HasilTarik.Halaman(it) } ?: HasilTarik.Gagal
            409 -> HasilTarik.PenandaTidakDikenal
            else -> HasilTarik.Gagal
        }
    }

    /** Kode status dan isi balasan, atau null bila server tidak bisa dihubungi. */
    private suspend fun minta(metode: String, jalur: String, token: String, body: String?): Pair<Int, String>? =
        withContext(Dispatchers.IO) {
            try {
                val s = (URL(alamatServer.trimEnd('/') + jalur).openConnection() as HttpURLConnection).apply {
                    requestMethod = metode
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Authorization", "Bearer $token")
                    if (body != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                    }
                }
                try {
                    if (body != null) s.outputStream.use { it.write(body.toByteArray()) }
                    val kode = s.responseCode
                    val aliran = if (kode in 200..299) s.inputStream else s.errorStream
                    kode to (aliran?.bufferedReader()?.use { it.readText() } ?: "")
                } finally {
                    s.disconnect()
                }
            } catch (e: IOException) {
                null
            }
        }

    companion object {
        /** Ukuran halaman cek berkala (bawaan server 200, maksimal 500). */
        const val UKURAN_HALAMAN = 200
        /** Panjang nama makanan paling banyak yang diterima server. */
        const val MAKS_NAMA = 100

        fun keTeksWaktu(ms: Long): String = Instant.ofEpochMilli(ms).toString()

        /** Server mengirim waktu UTC dengan 6 digit pecahan detik, mis. 2026-11-28T07:00:00.123000Z. */
        fun bacaWaktu(teks: String): Long = OffsetDateTime.parse(teks).toInstant().toEpochMilli()

        /** [dikirimPada] = jam HP saat mengirim (K-23). */
        fun entriKeJson(e: CatatanAsupan, dikirimPada: Long): JSONObject = JSONObject()
            .put("id", e.id)
            .put("tanggal", e.tanggal)
            // Server menerima nama paling panjang 100 huruf (mis. nama produk dari database produk bisa lebih panjang).
            .put("nama_makanan", e.namaMakanan?.trim()?.take(MAKS_NAMA)?.ifEmpty { null } ?: JSONObject.NULL)
            .put("karbohidrat_g", e.karbohidratG)
            .put("sumber", e.sumber.name.lowercase())
            .put("diubah_pada", keTeksWaktu(e.diubahPada))
            .put("dihapus_pada", e.dihapusPada?.let { keTeksWaktu(it) } ?: JSONObject.NULL)
            .put("dikirim_pada", keTeksWaktu(dikirimPada))
            // Entri dari versi database lama belum punya zona waktu: pakai zona HP saat ini.
            .put("zona_waktu", e.zonaWaktu ?: zonaWaktuSekarang())

        /** Server mewajibkan nilai batas > 0, juga untuk batas standar; dikirim nilai yang sedang dipakai. */
        fun pengaturanKeJson(p: Pengaturan, dikirimPada: Long): JSONObject = JSONObject()
            .put("jenis_batas", p.jenisBatas.name.lowercase())
            .put("nilai_batas_g", AturanBatas.nilaiBatas(p))
            .put("diubah_pada", keTeksWaktu(p.diubahPada))
            .put("dikirim_pada", keTeksWaktu(dikirimPada))

        /** Balasan PUT /sync/pengaturan: {"status": "diterima" | "diabaikan"}. */
        fun statusDiabaikan(teks: String): Boolean = try {
            JSONObject(teks).optString("status") == "diabaikan"
        } catch (e: Exception) {
            false
        }

        fun bacaHasilKirimEntri(teks: String): HasilKirim.Diterima? = try {
            val o = JSONObject(teks)
            HasilKirim.Diterima(daftarTeks(o.optJSONArray("diterima")), daftarTeks(o.optJSONArray("diabaikan")))
        } catch (e: Exception) {
            null
        }

        /** Null bila balasan tidak sesuai kontrak. */
        fun bacaHalaman(teks: String): HalamanPerubahan? = try {
            val o = JSONObject(teks)
            val entri = o.getJSONArray("entri").let { a -> (0 until a.length()).map { bacaEntri(a.getJSONObject(it)) } }
            val pengaturan = o.optJSONObject("pengaturan")?.let {
                PengaturanServer(
                    jenisBatas = JenisBatas.valueOf(it.getString("jenis_batas").uppercase()),
                    nilaiBatasG = it.getDouble("nilai_batas_g"),
                    diubahPada = bacaWaktu(it.getString("diubah_pada")),
                )
            }
            HalamanPerubahan(entri, pengaturan, o.getString("penanda"), o.optBoolean("masih_ada", false))
        } catch (e: Exception) {
            null
        }

        private fun bacaEntri(o: JSONObject) = EntriServer(
            id = o.getString("id"),
            tanggal = teksAtauNull(o, "tanggal"),
            namaMakanan = teksAtauNull(o, "nama_makanan"),
            karbohidratG = if (o.isNull("karbohidrat_g")) null else o.getDouble("karbohidrat_g"),
            sumber = teksAtauNull(o, "sumber")?.let { s -> SumberInput.entries.find { it.name.equals(s, ignoreCase = true) } },
            diubahPada = bacaWaktu(o.getString("diubah_pada")),
            dihapusPada = teksAtauNull(o, "dihapus_pada")?.let { bacaWaktu(it) },
        )

        private fun teksAtauNull(o: JSONObject, kunci: String): String? =
            if (o.isNull(kunci)) null else o.getString(kunci)

        private fun daftarTeks(a: JSONArray?): Set<String> =
            if (a == null) emptySet() else (0 until a.length()).map { a.getString(it) }.toSet()
    }
}
