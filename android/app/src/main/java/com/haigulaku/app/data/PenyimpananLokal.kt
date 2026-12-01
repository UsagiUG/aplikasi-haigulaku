package com.haigulaku.app.data

import kotlinx.coroutines.flow.Flow

/**
 * Penyimpanan data pengguna di HP (K-25). Implementasinya ([PenyimpananFirestore]) memakai
 * Firestore: salinan di HP (cache offline) menjadi penyimpanan lokal, dan Firestore yang
 * mengirim perubahan ke cloud serta menerima perubahan dari perangkat lain.
 *
 * Semua operasi tulis tidak menunggu balasan cloud: data langsung tersimpan di HP dan Flow
 * langsung berubah, juga saat offline.
 */
interface PenyimpananLokal {
    fun simpanEntri(entri: CatatanAsupan)

    /** Menghapus dokumen entri (tanpa tanda terhapus, K-25). */
    fun hapusEntri(id: String)

    /** Entri pada satu tanggal, terbaru di atas. */
    fun entriPadaTanggal(tanggal: String): Flow<List<CatatanAsupan>>

    /** Semua entri, terbaru di atas (histori semua hari). */
    fun semuaEntri(): Flow<List<CatatanAsupan>>

    /** Pengaturan batas harian, atau null bila belum pernah diatur. */
    fun pengaturan(): Flow<Pengaturan?>

    fun simpanPengaturan(pengaturan: Pengaturan)
}
