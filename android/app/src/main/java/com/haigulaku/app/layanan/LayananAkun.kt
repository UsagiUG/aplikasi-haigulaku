package com.haigulaku.app.layanan

import android.app.Activity
import android.content.Context
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.haigulaku.app.data.Akun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL

sealed interface HasilLogin {
    data class Berhasil(val akun: Akun) : HasilLogin
    data object Dibatalkan : HasilLogin
    data object GagalJaringan : HasilLogin
    data class Gagal(val pesan: String) : HasilLogin
}

/**
 * Login dengan Google dan menjaga sesi (K-05, K-10 perbaruiSesi).
 *
 * Token login (ID token Google) diverifikasi server. Token hanya disimpan di memori;
 * yang disimpan di HP hanya identitas akun, supaya pengguna tidak diminta login ulang.
 * Token baru diambil diam-diam dari akun Google yang sama saat dibutuhkan.
 */
class LayananAkun(
    context: Context,
    private val alamatServer: String,
    private val clientIdWeb: String,
) {
    private val prefs = context.getSharedPreferences("akun", Context.MODE_PRIVATE)
    private val _akun = MutableStateFlow(bacaAkun())
    /** Akun yang sedang login, atau null bila belum login. */
    val akun: StateFlow<Akun?> = _akun

    @Volatile private var token: String? = null
    @Volatile private var kedaluwarsaMs: Long = 0
    private val kunci = Mutex()

    /** Activity yang sedang tampil; Credential Manager butuh Activity untuk menampilkan pilihan akun. */
    var aktivitas: WeakReference<Activity>? = null

    val siap: Boolean get() = clientIdWeb.isNotBlank()

    suspend fun loginDenganGoogle(activity: Activity): HasilLogin {
        if (!siap) return HasilLogin.Gagal("Client ID Google belum diatur di aplikasi")
        val idToken = try {
            mintaToken(activity, hanyaAkunTerdaftar = false)
        } catch (e: GetCredentialCancellationException) {
            return HasilLogin.Dibatalkan
        } catch (e: NoCredentialException) {
            return HasilLogin.Gagal("Tidak ada akun Google di HP ini. Tambahkan akun di Pengaturan HP.")
        } catch (e: GetCredentialException) {
            return HasilLogin.Gagal("Login Google gagal: ${e.type}")
        }
        return when (val v = verifikasiDiServer(idToken)) {
            is HasilLogin.Berhasil -> {
                simpanAkun(v.akun)
                simpanToken(idToken)
                _akun.value = v.akun
                v
            }
            else -> v
        }
    }

    /**
     * Token yang masih berlaku untuk memanggil server, atau null bila tidak bisa didapat
     * (mis. tidak ada internet). Bila akun Google sudah tidak ada di HP, sesi dihapus
     * sehingga layar login muncul lagi.
     */
    suspend fun ambilToken(): String? = kunci.withLock {
        if (_akun.value == null) return null
        token?.let { if (System.currentTimeMillis() < kedaluwarsaMs - 60_000) return it }
        perbaruiSesi()
    }

    private suspend fun perbaruiSesi(): String? {
        val activity = aktivitas?.get() ?: return null
        return try {
            mintaToken(activity, hanyaAkunTerdaftar = true).also { simpanToken(it) }
        } catch (e: NoCredentialException) {
            keluarKarenaSesiHilang()
            null
        } catch (e: GetCredentialException) {
            null
        }
    }

    private suspend fun mintaToken(activity: Activity, hanyaAkunTerdaftar: Boolean): String {
        val opsi = GetGoogleIdOption.Builder()
            .setServerClientId(clientIdWeb)
            .setFilterByAuthorizedAccounts(hanyaAkunTerdaftar)
            .setAutoSelectEnabled(hanyaAkunTerdaftar)
            .build()
        val hasil = CredentialManager.create(activity)
            .getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(opsi).build())
        val c = hasil.credential
        if (c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return GoogleIdTokenCredential.createFrom(c.data).idToken
        }
        throw NoCredentialException("Bukan kredensial Google")
    }

    private suspend fun verifikasiDiServer(idToken: String): HasilLogin = withContext(Dispatchers.IO) {
        if (alamatServer.isBlank()) return@withContext HasilLogin.Gagal("Alamat server belum diatur")
        try {
            val s = (URL(alamatServer.trimEnd('/') + "/auth/google").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json")
            }
            try {
                s.outputStream.use { it.write(JSONObject().put("id_token", idToken).toString().toByteArray()) }
                when (s.responseCode) {
                    200 -> {
                        val o = JSONObject(s.inputStream.bufferedReader().use { it.readText() })
                        HasilLogin.Berhasil(Akun(o.getString("sub"), o.optString("email").ifBlank { null }, o.optString("name").ifBlank { null }))
                    }
                    401 -> HasilLogin.Gagal("Akun ditolak server")
                    else -> HasilLogin.Gagal("Server sedang bermasalah (kode ${s.responseCode})")
                }
            } finally {
                s.disconnect()
            }
        } catch (e: IOException) {
            HasilLogin.GagalJaringan
        }
    }

    private fun simpanToken(t: String) {
        token = t
        kedaluwarsaMs = waktuKedaluwarsa(t) ?: (System.currentTimeMillis() + 30 * 60_000)
    }

    private fun keluarKarenaSesiHilang() {
        prefs.edit().clear().apply()
        token = null
        _akun.value = null
    }

    private fun simpanAkun(a: Akun) {
        prefs.edit().putString("sub", a.sub).putString("email", a.email).putString("nama", a.nama).apply()
    }

    private fun bacaAkun(): Akun? {
        val sub = prefs.getString("sub", null) ?: return null
        return Akun(sub, prefs.getString("email", null), prefs.getString("nama", null))
    }

    companion object {
        /** Membaca klaim "exp" dari ID token (JWT) tanpa memverifikasi; verifikasi dilakukan server. */
        fun waktuKedaluwarsa(jwt: String): Long? = try {
            val bagian = jwt.split('.')[1]
            val json = String(Base64.decode(bagian, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            JSONObject(json).getLong("exp") * 1000
        } catch (e: Exception) {
            null
        }
    }
}
