package com.haigulaku.app.data

import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.haigulaku.app.data.DokumenFirestore.DOKUMEN_BATAS
import com.haigulaku.app.data.DokumenFirestore.KOLEKSI_ENTRI
import com.haigulaku.app.data.DokumenFirestore.KOLEKSI_PENGATURAN
import com.haigulaku.app.data.DokumenFirestore.KOLEKSI_PENGGUNA
import com.haigulaku.app.data.DokumenFirestore.TANGGAL
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * [PenyimpananLokal] di atas Firestore (K-25). Path: pengguna/{uid}/entri/{id} dan
 * pengguna/{uid}/pengaturan/batas.
 *
 * Tulisan tidak ditunggu (tanpa await): Firestore menyimpannya di cache HP lebih dulu, lalu
 * mengirimnya ke cloud saat online. Bila ditunggu, aplikasi akan macet selama offline.
 * Kegagalan hanya dicatat di Logcat, tanpa token atau isi entri.
 *
 * [uid] dibaca setiap kali dipakai, karena penyimpanan dibuat sebelum pengguna login.
 */
class PenyimpananFirestore(
    private val db: FirebaseFirestore,
    private val uid: () -> String?,
) : PenyimpananLokal {

    private fun pengguna(): DocumentReference =
        db.collection(KOLEKSI_PENGGUNA).document(uid() ?: error("Belum login"))

    override fun simpanEntri(entri: CatatanAsupan) {
        pengguna().collection(KOLEKSI_ENTRI).document(entri.id)
            .set(DokumenFirestore.dariEntri(entri))
            .addOnFailureListener { catat("simpan entri gagal", it) }
    }

    override fun hapusEntri(id: String) {
        pengguna().collection(KOLEKSI_ENTRI).document(id)
            .delete()
            .addOnFailureListener { catat("hapus entri gagal", it) }
    }

    // Diurutkan di aplikasi, supaya query hanya memakai satu field dan tidak perlu indeks gabungan.
    override fun entriPadaTanggal(tanggal: String): Flow<List<CatatanAsupan>> =
        dengarEntri { it.whereEqualTo(TANGGAL, tanggal) }

    override fun semuaEntri(): Flow<List<CatatanAsupan>> = dengarEntri { it }

    private fun dengarEntri(saring: (Query) -> Query): Flow<List<CatatanAsupan>> = callbackFlow {
        val pendengar: ListenerRegistration = saring(pengguna().collection(KOLEKSI_ENTRI))
            .addSnapshotListener { hasil, galat ->
                if (galat != null) {
                    // Mis. ditolak aturan keamanan. Layar tetap menampilkan data terakhir.
                    catat("baca entri gagal", galat)
                    return@addSnapshotListener
                }
                if (hasil != null) {
                    trySend(
                        hasil.documents
                            .mapNotNull { d -> d.data?.let { DokumenFirestore.keEntri(d.id, it) } }
                            .sortedWith(DokumenFirestore.urutanTerbaru)
                    )
                }
            }
        awaitClose { pendengar.remove() }
    }

    override fun pengaturan(): Flow<Pengaturan?> = callbackFlow {
        val pendengar = pengguna().collection(KOLEKSI_PENGATURAN).document(DOKUMEN_BATAS)
            .addSnapshotListener { hasil, galat ->
                if (galat != null) {
                    catat("baca batas gagal", galat)
                    return@addSnapshotListener
                }
                trySend(DokumenFirestore.kePengaturan(hasil?.data))
            }
        awaitClose { pendengar.remove() }
    }

    override fun simpanPengaturan(pengaturan: Pengaturan) {
        pengguna().collection(KOLEKSI_PENGATURAN).document(DOKUMEN_BATAS)
            .set(DokumenFirestore.dariPengaturan(pengaturan))
            .addOnFailureListener { catat("simpan batas gagal", it) }
    }

    private fun catat(pesan: String, e: Exception) {
        Log.w("Penyimpanan", "$pesan: ${e.javaClass.simpleName}")
    }
}
