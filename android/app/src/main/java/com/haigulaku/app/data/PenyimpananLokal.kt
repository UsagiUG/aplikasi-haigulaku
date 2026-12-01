package com.haigulaku.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.haigulaku.app.layanan.AturanGabung
import com.haigulaku.app.layanan.HalamanPerubahan
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PenyimpananLokal {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun simpanEntri(entri: CatatanAsupan)

    /** Entri yang belum dihapus pada satu tanggal, terbaru di atas. */
    @Query("SELECT * FROM catatan_asupan WHERE tanggal = :tanggal AND dihapusPada IS NULL ORDER BY dibuatPada DESC")
    abstract fun entriPadaTanggal(tanggal: String): Flow<List<CatatanAsupan>>

    /** Semua entri yang belum dihapus, terbaru di atas (histori semua hari). */
    @Query("SELECT * FROM catatan_asupan WHERE dihapusPada IS NULL ORDER BY tanggal DESC, dibuatPada DESC")
    abstract fun semuaEntri(): Flow<List<CatatanAsupan>>

    /** Tandai terhapus (bukan dibuang), supaya penghapusan ikut tersinkron. */
    @Query("UPDATE catatan_asupan SET dihapusPada = :waktu, diubahPada = :waktu, tersinkron = 0 WHERE id = :id AND dihapusPada IS NULL")
    abstract suspend fun tandaiTerhapus(id: String, waktu: Long): Int

    /**
     * Entri (termasuk yang terhapus) yang belum terkirim ke server: antrean offline.
     * Entri yang ditolak server tidak termasuk, supaya tidak dikirim ulang terus.
     */
    @Query("SELECT * FROM catatan_asupan WHERE tersinkron = 0 AND ditolakServer = 0 ORDER BY diubahPada")
    abstract suspend fun entriBelumTersinkron(): List<CatatanAsupan>

    /** Tandai entri yang isinya ditolak server (422), hanya bila entri tidak berubah sejak dikirim. */
    @Query("UPDATE catatan_asupan SET ditolakServer = 1 WHERE id = :id AND diubahPada = :diubahPada")
    abstract suspend fun tandaiDitolakServer(id: String, diubahPada: Long): Int

    /** Jumlah entri (belum dihapus) yang ditolak server, untuk pemberitahuan di dashboard. */
    @Query("SELECT COUNT(*) FROM catatan_asupan WHERE ditolakServer = 1 AND dihapusPada IS NULL")
    abstract fun jumlahDitolakServer(): Flow<Int>

    @Query("SELECT * FROM pengaturan WHERE id = 1")
    abstract fun pengaturan(): Flow<Pengaturan?>

    @Upsert
    abstract suspend fun simpanPengaturan(pengaturan: Pengaturan)

    // ---------- Sinkronisasi (K-19, K-20) ----------

    @Query("SELECT * FROM catatan_asupan WHERE id = :id")
    abstract suspend fun ambilEntri(id: String): CatatanAsupan?

    /** Menulis versi entri hasil aturan gabung (baru atau menimpa). */
    @Upsert
    abstract suspend fun timpaEntri(entri: CatatanAsupan)

    /**
     * Tandai sudah terkirim, tetapi hanya bila entri tidak berubah lagi sejak dikirim
     * (mis. dihapus saat pengiriman berjalan). Perubahan yang lebih baru tetap di antrean.
     */
    @Query("UPDATE catatan_asupan SET tersinkron = 1 WHERE id = :id AND diubahPada = :diubahPada")
    abstract suspend fun tandaiTersinkron(id: String, diubahPada: Long): Int

    @Query("SELECT * FROM pengaturan WHERE id = 1")
    abstract suspend fun pengaturanSekarang(): Pengaturan?

    @Query("UPDATE pengaturan SET tersinkron = 1 WHERE id = 1 AND diubahPada = :diubahPada")
    abstract suspend fun tandaiPengaturanTersinkron(diubahPada: Long): Int

    @Query("SELECT * FROM status_sinkronisasi WHERE id = 1")
    abstract suspend fun statusSinkronisasi(): StatusSinkronisasi?

    @Upsert
    abstract suspend fun simpanStatusSinkronisasi(status: StatusSinkronisasi)

    /** Penanda terakhir untuk akun [sub], atau "0" (dari awal) bila belum ada atau milik akun lain. */
    open suspend fun bacaPenanda(sub: String): String =
        statusSinkronisasi()?.takeIf { it.sub == sub }?.penanda ?: "0"

    open suspend fun simpanPenanda(sub: String, penanda: String) =
        simpanStatusSinkronisasi(StatusSinkronisasi(sub = sub, penanda = penanda))

    /**
     * Menerapkan satu halaman perubahan dari server dengan aturan gabung K-20, lalu menyimpan
     * penandanya, dalam satu transaksi. Bila terputus di tengah, tidak ada yang setengah jadi,
     * dan pemeriksaan berikutnya melanjutkan dari penanda halaman sebelumnya.
     * Total harian dan peringatan ikut diperbarui karena layar membaca Flow dari tabel ini.
     */
    @Transaction
    open suspend fun terapkanPerubahan(sub: String, halaman: HalamanPerubahan) {
        for (dariServer in halaman.entri) {
            AturanGabung.gabungEntri(ambilEntri(dariServer.id), dariServer)?.let { timpaEntri(it) }
        }
        halaman.pengaturan?.let { dariServer ->
            AturanGabung.gabungPengaturan(pengaturanSekarang(), dariServer)?.let { simpanPengaturan(it) }
        }
        simpanPenanda(sub, halaman.penanda)
    }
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

@Database(
    entities = [CatatanAsupan::class, Pengaturan::class, StatusSinkronisasi::class],
    version = 4,
    exportSchema = false,
)
@androidx.room.TypeConverters(PengubahData::class)
abstract class DatabaseHaiGulaKu : RoomDatabase() {
    abstract fun penyimpananLokal(): PenyimpananLokal

    companion object {
        /** Versi 2: tabel penanda sinkronisasi. Data entri dan batas yang sudah ada tetap. */
        val MIGRASI_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `status_sinkronisasi` " +
                        "(`id` INTEGER NOT NULL, `sub` TEXT, `penanda` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        /** Versi 3: zona waktu entri (K-23). Entri lama tanpa zona waktu (null). */
        val MIGRASI_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `catatan_asupan` ADD COLUMN `zonaWaktu` TEXT")
            }
        }

        /** Versi 4: tanda entri yang ditolak server. Entri lama dianggap belum pernah ditolak. */
        val MIGRASI_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `catatan_asupan` ADD COLUMN `ditolakServer` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun buat(context: Context): DatabaseHaiGulaKu =
            Room.databaseBuilder(context, DatabaseHaiGulaKu::class.java, "haigulaku.db")
                .addMigrations(MIGRASI_1_2, MIGRASI_2_3, MIGRASI_3_4)
                .build()
    }
}
