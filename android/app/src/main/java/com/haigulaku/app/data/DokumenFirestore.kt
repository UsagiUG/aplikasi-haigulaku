package com.haigulaku.app.data

import com.haigulaku.app.layanan.AturanBatas
import java.util.Date

/**
 * Bentuk dokumen Firestore (K-25). Nama field di sini harus sama dengan aturan keamanan
 * di android/firestore.rules (K-26). Dipisah dari [PenyimpananFirestore] supaya bisa diuji
 * tanpa Firebase.
 */
object DokumenFirestore {
    const val KOLEKSI_PENGGUNA = "pengguna"
    const val KOLEKSI_ENTRI = "entri"
    const val KOLEKSI_PENGATURAN = "pengaturan"
    const val DOKUMEN_BATAS = "batas"

    const val TANGGAL = "tanggal"
    const val NAMA_MAKANAN = "nama_makanan"
    const val KARBOHIDRAT_G = "karbohidrat_g"
    const val SUMBER = "sumber"
    const val DIBUAT_PADA = "dibuat_pada"

    const val JENIS_BATAS = "jenis_batas"
    const val NILAI_KUSTOM_G = "nilai_kustom_g"

    /** Isi dokumen entri. Id entri menjadi id dokumen, jadi tidak ikut di isi. */
    fun dariEntri(e: CatatanAsupan): Map<String, Any?> = mapOf(
        TANGGAL to e.tanggal,
        NAMA_MAKANAN to e.namaMakanan,
        KARBOHIDRAT_G to e.karbohidratG,
        SUMBER to e.sumber.kode,
        // Date ditulis Firestore sebagai timestamp.
        DIBUAT_PADA to Date(e.dibuatPada),
    )

    /**
     * Membaca dokumen entri. Null bila isinya tidak sah, supaya data rusak tidak tampil.
     * Aturan keamanan sudah menolak data seperti itu; ini hanya berjaga-jaga.
     */
    fun keEntri(id: String, d: Map<String, Any?>): CatatanAsupan? {
        val tanggal = d[TANGGAL] as? String ?: return null
        val karbo = (d[KARBOHIDRAT_G] as? Number)?.toDouble() ?: return null
        if (!AturanBatas.gramEntriSah(karbo)) return null
        val sumber = SumberInput.dariKode(d[SUMBER] as? String) ?: return null
        val dibuat = waktuMs(d[DIBUAT_PADA]) ?: return null
        return CatatanAsupan(
            id = id,
            tanggal = tanggal,
            namaMakanan = (d[NAMA_MAKANAN] as? String)?.takeIf { it.isNotBlank() },
            karbohidratG = karbo,
            sumber = sumber,
            dibuatPada = dibuat,
        )
    }

    fun dariPengaturan(p: Pengaturan): Map<String, Any?> = mapOf(
        JENIS_BATAS to p.jenisBatas.kode,
        NILAI_KUSTOM_G to if (p.jenisBatas == JenisBatas.KUSTOM) p.nilaiKustomG else null,
    )

    /** Null bila dokumen tidak ada atau isinya tidak sah (batas standar yang dipakai). */
    fun kePengaturan(d: Map<String, Any?>?): Pengaturan? {
        if (d == null) return null
        return when (JenisBatas.dariKode(d[JENIS_BATAS] as? String)) {
            JenisBatas.STANDAR -> Pengaturan(JenisBatas.STANDAR, null)
            JenisBatas.KUSTOM -> {
                val nilai = (d[NILAI_KUSTOM_G] as? Number)?.toDouble() ?: return null
                if (!AturanBatas.gramBatasSah(nilai)) return null
                Pengaturan(JenisBatas.KUSTOM, nilai)
            }
            null -> null
        }
    }

    /** Timestamp Firestore dibaca sebagai com.google.firebase.Timestamp; Date diterima juga. */
    private fun waktuMs(v: Any?): Long? = when (v) {
        is com.google.firebase.Timestamp -> v.toDate().time
        is Date -> v.time
        is Number -> v.toLong()
        else -> null
    }

    /** Urutan histori: tanggal terbaru dulu, lalu waktu dicatat terbaru dulu. */
    val urutanTerbaru: Comparator<CatatanAsupan> =
        compareByDescending<CatatanAsupan> { it.tanggal }.thenByDescending { it.dibuatPada }
}
