package com.haigulaku.app.data

/** Identitas pengguna dari Google (bagian 3 spec). [sub] = id akun Google yang tetap. */
data class Akun(val sub: String, val email: String?, val nama: String?)
