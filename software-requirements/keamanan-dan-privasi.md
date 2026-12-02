# Keamanan dan Privasi HaiGulaKu

Dokumen ini menjawab pertanyaan "data apa yang disimpan, di mana, dan siapa yang bisa melihatnya".
Setiap bagian diawali versi sederhana, lalu rincian teknis.

## 1. Ringkasan sederhana

- Pengguna masuk dengan akun Google. Catatan asupan disimpan di akun itu dan hanya bisa dibaca pemiliknya.
- Foto label gizi dikirim ke server OCR hanya untuk dibaca, lalu dibuang. Foto tidak disimpan.
- Pencarian barcode hanya mengirim nomor barcode ke Open Food Facts, tanpa identitas pengguna.
- Aplikasi belum punya tombol keluar dan hapus akun. Ini diakui sebagai keterbatasan (bagian 6).

## 2. Data yang disimpan dan lokasinya

| Data | Tempat | Catatan |
|-|-|-|
| Akun (UID, email, nama dari Google) | Firebase Authentication | Dikelola Google |
| Entri asupan dan pengaturan batas | Cloud Firestore, wilayah Jakarta | Subkoleksi `entri` dan `pengaturan` per pengguna |
| Cache offline | Penyimpanan lokal aplikasi | `allowBackup=false`, tidak ikut backup Android; belum dienkripsi tambahan |
| Foto label gizi | Dikirim ke container app (Azure, Central India) lalu ke Azure AI Vision | Tidak disimpan di server; lihat catatan wilayah |
| Nomor barcode | Open Food Facts | Hanya kode barcode |

Catatan wilayah: menurut `spike-ocr/PANDUAN.md`, resource Vision berhasil dibuat di `eastasia` sedangkan container app
di `centralindia`, jadi foto kemungkinan melewati dua wilayah. **Perlu dicek di portal Azure** dan dokumen ini
diperbarui sesuai hasilnya.

## 3. Kontrol keamanan yang sudah ada

- Aturan Firestore (`android/firestore.rules`): pengguna hanya mengakses data miliknya sendiri.
- `POST /ocr` wajib token Google (tanda tangan, masa berlaku, audience, email terverifikasi); tanpa token ditolak 401 sebelum Azure dipanggil.
- Batas ukuran foto 6 MB dan pemeriksaan jenis file; kode uji `/sampel` dibandingkan dalam waktu konstan.
- Docker berjalan sebagai user biasa; halaman dokumentasi API (`/docs`, `/redoc`) dimatikan.
- Azure Vision tier F0: 20 foto per menit dan 5.000 per bulan; kelebihan ditolak, tidak ditagih.
- Aplikasi: `allowBackup=false` dan `usesCleartextTraffic=false` (hanya HTTPS).
- Layar login memuat pemberitahuan privasi.

## 4. Ancaman utama dan penanganannya

| Ancaman | Penanganan sekarang | Sisa risiko |
|-|-|-|
| Akses data pengguna lain | Aturan Firestore per UID | Belum ada App Check |
| Penyalahgunaan endpoint OCR | Token Google + kuota F0 | Satu akun bisa menghabiskan kuota semua orang; belum ada batas per akun |
| Penyadapan jaringan | HTTPS saja | - |
| Kehilangan data | Firestore tersinkron | Belum ada pencadangan terjadwal |
| Halaman uji publik (`GET /`, `GET /ocr`) | Hanya memuat form | Sebaiknya dimatikan setelah uji selesai |

## 5. Hak pengguna

Belum tersedia: hapus akun, ekspor data pribadi, edit entri, keluar/ganti akun. Spec menaruhnya di luar cakupan.

## 6. Keterbatasan dan rencana lanjutan

Belum dikerjakan: logout dan ganti akun, hapus akun, R8/minify dan pembaruan Firebase BoM, anggaran Azure dan kuota
Firestore, pencadangan Firestore, batas permintaan per akun, App Check, batas tulis per akun di aturan Firestore,
penyatuan wilayah Azure, saran verifikasi dua langkah Google, enkripsi cache lokal.
