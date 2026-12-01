package com.haigulaku.app.data

/**
 * Identitas pengguna (bagian 3 spec). [uid] = id akun di Firebase Authentication, tetap untuk
 * akun Google yang sama dan dipakai sebagai nama folder data di Firestore (pengguna/{uid}).
 */
data class Akun(val uid: String, val email: String?, val nama: String?)
