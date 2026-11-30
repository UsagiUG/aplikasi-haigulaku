package com.haigulaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Penanda cek berkala (K-20). Hanya ada satu baris (id = 1).
 *
 * [penanda] diterima dari server dan disimpan apa adanya (tidak dihitung atau dibandingkan).
 * [sub] = akun pemilik penanda; bila akun yang login berbeda, penanda dianggap "0" (dari awal).
 */
@Entity(tableName = "status_sinkronisasi")
data class StatusSinkronisasi(
    @PrimaryKey val id: Int = 1,
    val sub: String?,
    val penanda: String,
)
