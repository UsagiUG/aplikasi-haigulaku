package com.haigulaku.app.layanan

import android.app.Activity
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.haigulaku.app.data.Akun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.lang.ref.WeakReference

sealed interface HasilLogin {
    data class Berhasil(val akun: Akun) : HasilLogin
    data object Dibatalkan : HasilLogin
    data object GagalJaringan : HasilLogin
    data class Gagal(val pesan: String) : HasilLogin
}

/**
 * Login dengan Google lewat Firebase Authentication, dan menjaga sesi (K-25).
 *
 * Token Google (ID token) diambil lewat Credential Manager, lalu dipakai untuk login ke Firebase.
 * Firebase menyimpan sesinya sendiri di HP, sehingga pengguna tidak diminta login ulang.
 * Setelah login, data akun di Firestore terbaca otomatis (Pulihkan Data).
 *
 * Token Google yang sama juga dipakai untuk POST /ocr di server OCR. Token itu hanya disimpan
 * di memori, dan token baru diambil diam-diam dari akun Google yang sama saat dibutuhkan.
 */
class LayananAkun(
    private val auth: FirebaseAuth,
    private val clientIdWeb: String,
) {
    private val _akun = MutableStateFlow(auth.currentUser?.let(::keAkun))
    /** Akun yang sedang login, atau null bila belum login. */
    val akun: StateFlow<Akun?> = _akun

    init {
        // Ikuti perubahan sesi Firebase (login, atau sesi dihapus).
        auth.addAuthStateListener { _akun.value = it.currentUser?.let(::keAkun) }
    }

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
        return try {
            val hasil = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            val user = hasil.user ?: return HasilLogin.Gagal("Login gagal, coba lagi")
            simpanToken(idToken)
            HasilLogin.Berhasil(keAkun(user).also { _akun.value = it })
        } catch (e: FirebaseNetworkException) {
            HasilLogin.GagalJaringan
        } catch (e: FirebaseAuthException) {
            HasilLogin.Gagal("Login ditolak (${e.errorCode})")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HasilLogin.Gagal("Login gagal: ${e.javaClass.simpleName}")
        }
    }

    /**
     * Token Google yang masih berlaku untuk memanggil server OCR, atau null bila tidak bisa didapat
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

    private fun simpanToken(t: String) {
        token = t
        kedaluwarsaMs = waktuKedaluwarsa(t) ?: (System.currentTimeMillis() + 30 * 60_000)
    }

    /**
     * Akun Google sudah tidak ada di HP. Sesi Firebase dihapus supaya layar login muncul lagi.
     * Data yang belum terkirim tetap di antrean Firestore dan dikirim setelah login ulang dengan akun yang sama.
     */
    private fun keluarKarenaSesiHilang() {
        token = null
        auth.signOut()
    }

    private fun keAkun(u: FirebaseUser) = Akun(u.uid, u.email, u.displayName)

    companion object {
        /** Membaca klaim "exp" dari ID token (JWT) tanpa memverifikasi; verifikasi dilakukan Firebase dan server OCR. */
        fun waktuKedaluwarsa(jwt: String): Long? = try {
            val bagian = jwt.split('.')[1]
            val json = String(Base64.decode(bagian, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            JSONObject(json).getLong("exp") * 1000
        } catch (e: Exception) {
            null
        }
    }
}
