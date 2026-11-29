# Hasil spike sinkronisasi HaiGulaKu

> Status: **DRAF**. Bagian bertanda **[ISI]** harus diisi setelah test dijalankan di laptop dan kuota Azure dicek di portal.

- Pelaksana: Eusebia
- Branch: `spike-sync`
- Mulai: **[ISI tanggal dan jam]** · Selesai: **[ISI]** · Total waktu: **[ISI]**
- Hasil test otomatis (`python -m pytest`, Python 3.14 di Windows): **30 passed, 92 warnings**
  (versi pertama: 21 passed, 73 warnings).
  Warning berasal dari FastAPI 0.115.6 (versi yang sama dengan spike-server) yang memakai
  `asyncio.iscoroutinefunction`, yang sudah usang di Python 3.14. Tidak memengaruhi hasil. Image Docker memakai
  Python 3.12, jadi warning ini tidak muncul di server.
- Uji manual di http://localhost:8000 dengan login Google asli (akun test user): login berhasil (HTTP 200,
  `sub` dan email kembali), kirim entri contoh, atur batas 130 g, dan pulihkan berhasil. Setelah entri
  dihapus, pulihkan mengembalikan entri itu dengan `dihapus_pada` terisi dan `nama_makanan`,
  `karbohidrat_g`, `sumber` bernilai `null` (isi entri terhapus sudah dibuang dari server).

## Kesimpulan singkat

Sinkronisasi arah kirim + pemulihan sekali setelah login **bisa dibuat** dengan tiga endpoint dan satu tabel entri + satu tabel pengaturan per akun. Kontrak awal sinkronisasi cukup, dengan beberapa perubahan kecil (lihat di bawah). Hambatan utama untuk versi asli adalah **penyimpanan permanen di Azure**, bukan logika sinkronisasinya.

## 1. Apakah kontrak API cukup untuk aturan sinkronisasi?

| Aturan (software requirements bagian 4) | Cara dipenuhi | Test |
|---|---|---|
| Entri baru, penghapusan, dan perubahan batas dicadangkan otomatis | `POST /sync/entri` (entri baru dan hapus), `PUT /sync/pengaturan` (batas) | `test_entri_baru_...`, `test_pengaturan_...` |
| Offline tetap jalan, dikirim kemudian, gagal dicoba lagi | Kiriman ulang aman (idempoten), jadi aplikasi boleh mengirim ulang kapan saja | `test_kirim_ulang_aman_tidak_dobel` |
| Entri yang dihapus tidak muncul lagi, termasuk setelah pemulihan | Tombstone, dan `GET /sync/pulihkan` ikut mengirim entri terhapus | `test_hapus_lalu_pulihkan_tetap_terhapus` |
| Bila data berbeda, data paling baru dipakai | Bandingkan `diubah_pada` (dalam UTC) | `test_versi_lebih_lama_diabaikan`, `test_zona_waktu_...` |
| Pengguna hanya bisa membaca dan menulis datanya sendiri | Akun diambil dari `sub` di token Google, data disimpan per (sub, id) | `test_akun_a_tidak_bisa_melihat_data_akun_b` |
| Token tidak sah ditolak | 401 untuk tanpa header, token palsu, atau bukan Bearer | `test_token_tidak_sah_ditolak_401` |
| Nama makanan boleh kosong | `nama_makanan` opsional; teks kosong disimpan sebagai `null` | `test_nama_makanan_boleh_kosong` |

**Jawaban: cukup**, dengan perubahan berikut.

### Perubahan dari kontrak awal (dan alasannya)

1. **Penghapusan bersifat final.** Entri yang sudah terhapus tidak bisa ditimpa lagi, walaupun ada kiriman versi tidak terhapus dengan `diubah_pada` lebih baru. Penghapusan juga selalu menang atas versi tidak terhapus. Alasan: aturan "entri yang dihapus tidak boleh muncul lagi" tetap terjaga walaupun jam HP salah, dan aplikasi tidak punya fitur edit atau batal hapus.
2. **Isi entri terhapus dibuang dari server.** Untuk tombstone, server hanya menyimpan `id`, `tanggal`, `diubah_pada`, dan `dihapus_pada`. Alasan: minimisasi data (UU No. 27 Tahun 2022). Data kesehatan yang sudah dihapus pengguna tidak perlu disimpan.
3. **Arti "diterima" dan "diabaikan".** `diterima` = server sekarang menyimpan versi ini, termasuk kiriman ulang versi yang sama dan penghapusan untuk entri yang memang sudah terhapus. `diabaikan` = server menyimpan versi lain yang menang. **Aplikasi boleh menandai keduanya sebagai sudah tercadangkan**, karena keduanya berarti server sudah punya keputusan akhir.
4. **Validasi lebih ketat:** waktu wajib memakai zona waktu (misalnya akhiran `Z`), kolom asing ditolak, nama makanan **boleh kosong** dan paling panjang 100 karakter, daftar entri 1–500 per permintaan, `nilai_batas_g` lebih dari 0 sampai 1000.
5. `PUT /sync/pengaturan` membalas `{"status": "diterima" | "diabaikan"}`.
6. **Waktu dari masa depan ditolak (422).** `diubah_pada` dan `dihapus_pada` yang lebih dari **5 menit di depan jam server** ditolak. Alasan: tanpa aturan ini, satu kiriman dari HP dengan jam salah (misalnya tahun 2099) akan selalu "paling baru", sehingga semua perubahan yang benar sesudahnya diabaikan selamanya.

### Kontrak final

Semua endpoint `/sync/*` wajib `Authorization: Bearer <ID token Google>`. Token diverifikasi seperti `/auth/google` (tanda tangan, masa berlaku, audience = Client ID, email terverifikasi).

| Endpoint | Body | Balasan |
|---|---|---|
| `POST /sync/entri` | `{"entri": [{id, tanggal, nama_makanan, karbohidrat_g, sumber, diubah_pada, dihapus_pada}]}` | `{"diterima": [...], "diabaikan": [...]}` |
| `PUT /sync/pengaturan` | `{jenis_batas, nilai_batas_g, diubah_pada}` | `{"status": "diterima" \| "diabaikan"}` |
| `GET /sync/pulihkan` | – | `{"entri": [... termasuk terhapus ...], "pengaturan": {...} \| null}` |

Kode status: 200 berhasil, 401 token tidak sah, 422 isian tidak valid (termasuk waktu lebih dari 5 menit di depan jam server), 503 `GOOGLE_CLIENT_ID` belum diset.

Kunci publik Google untuk memverifikasi token **disimpan sementara (cache)** dengan `CacheControl`, sesuai header Cache-Control dari Google, seperti yang disarankan dokumentasi google-auth. Tanpa cache, setiap permintaan `/sync` mengunduh ulang kunci itu, sehingga lebih lambat dan ikut gagal bila Google lambat.

## 2. Penyimpanan server

- **Lokal (spike):** SQLite, semua akses database di `db.py` (kelas `PenyimpananSQLite` dengan tiga fungsi). Endpoint tidak perlu diubah bila database diganti.
- **Azure:** SQLite di dalam container **tidak bisa dipakai**, karena file hilang saat container restart atau deploy ulang. Di Dockerfile, lokasi database sengaja diarahkan ke `/tmp/sync.db` supaya jelas sementara.

Perbandingan (kuota gratis **wajib dicek langsung di portal Azure**, bukan dari ingatan):

| Kandidat | Cocok dengan kode sekarang | Kuota gratis Azure for Students | Catatan |
|---|---|---|---|
| Azure Database for PostgreSQL Flexible Server | Tinggi: SQL dan `ON CONFLICT ... DO UPDATE` hampir sama dengan SQLite | **[ISI dari portal]** | Perlu kelas `PenyimpananPostgres` dengan tiga fungsi yang sama |
| Azure Cosmos DB (tier gratis) | Sedang: tanpa SQL relasional, aturan "yang lebih baru menang" ditulis ulang | **[ISI dari portal]** | Penyimpanan dokumen JSON per akun |

Rekomendasi: **[ISI setelah cek portal]**. Bila kuota gratis PostgreSQL tersedia, PostgreSQL paling sedikit mengubah kode.

## 3. Perkiraan waktu untuk versi asli

**[ISI, diskusikan dengan Kelompok]**. Pekerjaan yang perlu dihitung:

- Kelas penyimpanan untuk database Azure pilihan, beserta test-nya
- Pengaturan koneksi database lewat secret Azure (bukan di kode)
- Deploy dan uji dari HP
- Sisi aplikasi Android: antrean entri belum tercadangkan, coba ulang, tandai tercadangkan, dan pemulihan setelah login

## 4. Risiko

| Risiko | Dampak | Usulan |
|---|---|---|
| "Paling baru" memakai jam HP, dan jam HP bisa salah | Versi yang salah bisa menang | Waktu lebih dari 5 menit di depan jam server ditolak, sehingga jam yang terlalu cepat tidak bisa mengunci data. Penghapusan dibuat final. Jam yang terlalu lambat masih berisiko kecil, karena aplikasi tidak punya fitur edit entri |
| ID token Google berlaku sekitar 1 jam | Sinkronisasi gagal 401 bila token kedaluwarsa | Aplikasi meminta token baru (`perbaruiSesi()`) lalu mengirim ulang |
| SQLite di container hilang saat restart | Semua cadangan hilang | Wajib pindah ke database permanen sebelum dipakai |
| Tombstone menumpuk selamanya | Database dan balasan pulihkan membesar | Untuk spike tidak masalah. Nanti bisa dibersihkan setelah waktu tertentu |
| `GET /sync/pulihkan` mengirim semua data sekaligus | Lambat bila riwayat sangat panjang | Tambahkan pembagian halaman (pagination) bila perlu |
| Belum ada pembatasan jumlah permintaan (rate limit) | Server bisa dibanjiri permintaan | Tambahkan di versi asli |
| Data kesehatan tersimpan di server | Kewajiban UU PDP | Belum ada hapus akun di server (di luar cakupan); perlu kebijakan privasi |

## 5. Keamanan yang sudah diterapkan

- Akun selalu dari `sub` token Google yang diverifikasi server, bukan dari data kiriman aplikasi.
- Data disimpan dan dibaca per akun.
- Semua perintah SQL memakai parameter (`?`), mencegah SQL injection.
- Validasi isian dengan Pydantic sebelum data masuk database.
- Token tidak pernah ditulis ke log. Log hanya mencatat jumlah entri.
- Waktu dari masa depan (lebih dari 5 menit) ditolak, supaya jam perangkat yang salah tidak bisa mengunci data.
- Kunci publik Google di-cache, sehingga verifikasi token tidak bergantung pada unduhan ulang di setiap permintaan.
- Verifikasi token palsu hanya ada di dalam test (`app.dependency_overrides`), tidak ada mode login palsu di server.
- Client ID dibaca dari variabel lingkungan `GOOGLE_CLIENT_ID`, tidak ditulis di kode.
- Container berjalan sebagai user biasa, bukan root.
