# Aplikasi Android HaiGulaKu

Kotlin + Jetpack Compose. Login dan penyimpanan data memakai Firebase (Authentication dan Firestore, K-25). Spesifikasi: `software-requirements/spec.md`.

## Menjalankan
1. Android Studio: **File > Open**, pilih folder `android` ini (bukan folder repo). Pastikan foldernya ada di worktree `firestore`, bukan worktree `android` yang lama.
2. Tunggu *Gradle sync* selesai (pertama kali beberapa menit).
3. Sambungkan HP (USB debugging aktif), pilih HP di daftar perangkat, tekan **Run**.

## Firebase
- `app/google-services.json` berisi konfigurasi project Firebase `haigulaku`. Tanpa berkas ini, build gagal. Berkas ini bukan rahasia: data dijaga oleh login dan aturan keamanan Firestore.
- Firebase ada di project Google Cloud yang sama dengan Client ID login (project number 30804159252). Login Google aktif di Authentication, dan Firestore ada di asia-southeast2 (Jakarta).
- Setiap laptop punya SHA-1 kunci debug sendiri. Teman tim yang menjalankan dari laptopnya perlu menambahkan SHA-1-nya di Firebase Console (Project settings > Your apps > Add fingerprint). Tanpa itu, login Google gagal.
- Cara mengambil SHA-1 kunci debug (PowerShell, jalankan setelah Run pertama):
  `& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android`
  Ambil nilai di baris `SHA1:` (tanpa tulisan `SHA1:`).
- Aturan keamanan Firestore ada di `firestore.rules` (K-26). Bila berkas ini diubah, tempel isinya di Firebase Console > Firestore Database > Rules, lalu Publish. Nama field dan angka batas di aturan itu harus sama dengan `data/DokumenFirestore.kt` dan `layanan/AturanBatas.kt`.

## Pengaturan (gradle.properties)
- `haigulaku.serverUrl`: alamat server OCR (spike-ocr di Azure), tanpa garis miring di akhir. Hanya dipakai untuk scan label gizi.
- `haigulaku.googleClientIdWeb`: Client ID Web Google, sama dengan `GOOGLE_CLIENT_ID` di server OCR. Token Google dengan Client ID ini dipakai untuk login ke Firebase dan untuk `POST /ocr`.

## Test
Unit test ada di `app/src/test`. Jalankan dari Android Studio (klik kanan folder `test` > *Run Tests*) atau `.\gradlew test`. Test tidak membutuhkan Firebase: LayananAsupan diuji dengan penyimpanan palsu di memori.

## Struktur
- `data/`: CatatanAsupan, Pengaturan, Akun, PenyimpananLokal (antarmuka), PenyimpananFirestore (PenyimpananLokal di atas Firestore), DokumenFirestore (nama field dan bentuk dokumen Firestore, diuji).
- `layanan/`: LayananAsupan (catat, total harian, histori, hapus, batas asupan), LayananMenu (cari menu lokal), LayananProduk (barcode lewat Open Food Facts, label gizi lewat server OCR, ping `/health`), LayananAkun (login Google lewat Firebase Authentication dan token untuk server OCR), AturanBatas (aturan murni yang diuji).
- `assets/menu.json`: data menu contoh (nilai perkiraan, perlu diperiksa).
- `ui/`: layar Compose.

## Catatan
- Scan barcode hanya menerima EAN-13 dan UPC-A. Barcode pendek (EAN-8, UPC-E) sengaja dimatikan: potongan barcode EAN-13 yang tertutup sebagian bisa terbaca sebagai barcode pendek yang sah (uji: 8888166989399 terbaca 18821026, produk lain). Produk dengan barcode pendek tetap bisa dicatat lewat scan label gizi atau input manual. Selain itu, kode baru diterima setelah terbaca sama 3 kali berturut-turut.
- Baris versi di bawah dashboard: versi, hash commit terakhir yang mengubah folder `android` (`*` = ada perubahan belum di-commit), dan jam build.
- Nilai batas standar (`AturanBatas.BATAS_STANDAR_G`) masih sementara, menunggu sumber resmi.
- Data di Firestore (K-25): satu dokumen per entri di `pengguna/{uid}/entri/{id}`, dan satu dokumen batas asupan di `pengguna/{uid}/pengaturan/batas`.
- Sinkronisasi (K-25):
  - Entri baru, hapus entri, dan perubahan batas asupan disimpan ke cache Firestore di HP tanpa menunggu balasan cloud, jadi tetap berjalan tanpa internet. Firestore mengirimnya ke cloud saat online, dan menerima perubahan dari HP lain selama aplikasi terbuka.
  - Setelah login, data akun di Firestore terbaca otomatis (Pulihkan Data).
  - Hapus entri menghapus dokumennya, tanpa tanda terhapus, dan tidak bisa dibatalkan.
  - Tulisan yang ditolak aturan keamanan dibatalkan di HP tanpa pesan. Karena itu, aplikasi memeriksa batas yang sama sebelum menyimpan: karbohidrat entri 0 sampai 1000 g (K-27), batas asupan kustom lebih dari 0 sampai 1000 g, nama makanan paling banyak 100 huruf (K-26).
  - Sinkronisasi hanya berjalan selama aplikasi terbuka. Sinkronisasi saat aplikasi tidak dibuka adalah pekerjaan lanjutan.
- Saat layar scan barcode atau scan label gizi dibuka, aplikasi memanggil `GET /health` di server OCR tanpa menunggu, supaya server sudah bangun saat foto dikirim (paling sering sekali per menit).
