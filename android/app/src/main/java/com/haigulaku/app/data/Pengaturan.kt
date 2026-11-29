package com.haigulaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class JenisBatas { STANDAR, KUSTOM }

/** Pengaturan batas harian. Hanya ada satu baris (id = 1). */
@Entity(tableName = "pengaturan")
data class Pengaturan(
    @PrimaryKey val id: Int = 1,
    val jenisBatas: JenisBatas = JenisBatas.STANDAR,
    /** Nilai batas kustom. Dipakai hanya bila [jenisBatas] = KUSTOM. */
    val nilaiKustomG: Double? = null,
    val diubahPada: Long = 0,
    val tersinkron: Boolean = true,
)
