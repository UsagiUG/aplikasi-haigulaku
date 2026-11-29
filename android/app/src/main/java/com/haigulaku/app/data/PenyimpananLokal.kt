package com.haigulaku.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PenyimpananLokal {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun simpanEntri(entri: CatatanAsupan)

    /** Entri yang belum dihapus pada satu tanggal, terbaru di atas. */
    @Query("SELECT * FROM catatan_asupan WHERE tanggal = :tanggal AND dihapusPada IS NULL ORDER BY dibuatPada DESC")
    fun entriPadaTanggal(tanggal: String): Flow<List<CatatanAsupan>>

    /** Semua entri yang belum dihapus, terbaru di atas (histori semua hari). */
    @Query("SELECT * FROM catatan_asupan WHERE dihapusPada IS NULL ORDER BY tanggal DESC, dibuatPada DESC")
    fun semuaEntri(): Flow<List<CatatanAsupan>>

    /** Tandai terhapus (bukan dibuang), supaya penghapusan ikut tersinkron. */
    @Query("UPDATE catatan_asupan SET dihapusPada = :waktu, diubahPada = :waktu, tersinkron = 0 WHERE id = :id AND dihapusPada IS NULL")
    suspend fun tandaiTerhapus(id: String, waktu: Long): Int

    /** Entri (termasuk yang terhapus) yang belum terkirim ke server. */
    @Query("SELECT * FROM catatan_asupan WHERE tersinkron = 0")
    suspend fun entriBelumTersinkron(): List<CatatanAsupan>

    @Query("SELECT * FROM pengaturan WHERE id = 1")
    fun pengaturan(): Flow<Pengaturan?>

    @Upsert
    suspend fun simpanPengaturan(pengaturan: Pengaturan)
}

class PengubahData {
    @androidx.room.TypeConverter
    fun dariSumber(s: SumberInput): String = s.name

    @androidx.room.TypeConverter
    fun keSumber(s: String): SumberInput = SumberInput.valueOf(s)

    @androidx.room.TypeConverter
    fun dariJenis(j: JenisBatas): String = j.name

    @androidx.room.TypeConverter
    fun keJenis(j: String): JenisBatas = JenisBatas.valueOf(j)
}

@Database(entities = [CatatanAsupan::class, Pengaturan::class], version = 1, exportSchema = false)
@androidx.room.TypeConverters(PengubahData::class)
abstract class DatabaseHaiGulaKu : RoomDatabase() {
    abstract fun penyimpananLokal(): PenyimpananLokal

    companion object {
        fun buat(context: Context): DatabaseHaiGulaKu =
            Room.databaseBuilder(context, DatabaseHaiGulaKu::class.java, "haigulaku.db").build()
    }
}
