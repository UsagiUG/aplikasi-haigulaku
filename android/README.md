# Aplikasi Android HaiGulaKu

Kotlin + Jetpack Compose, penyimpanan lokal Room. Spesifikasi: `software-requirements/spec.md`.

## Menjalankan
1. Android Studio: **File > Open**, pilih folder `android` ini (bukan folder repo).
2. Tunggu *Gradle sync* selesai (pertama kali beberapa menit).
3. Sambungkan HP (USB debugging aktif), pilih HP di daftar perangkat, tekan **Run**.

## Pengaturan (gradle.properties)
- `haigulaku.serverUrl`: alamat server (spike-ocr di Azure), tanpa garis miring di akhir. Dipakai untuk login dan OCR.
- `haigulaku.syncUrl`: alamat server sinkronisasi (spike-sync), tanpa garis miring di akhir. Kosong = memakai `haigulaku.serverUrl` (bila sinkronisasi sudah satu server dengan OCR). Selama server sinkronisasi belum jalan, aplikasi tetap bekerja; perubahan menunggu di antrean.
- `haigulaku.googleClientIdWeb`: Client ID Web Google, sama dengan `GOOGLE_CLIENT_ID` di server. Selain itu, Google Cloud perlu client bertipe Android dengan paket `com.haigulaku.app` dan SHA-1 kunci debug laptop.
- Cara mengambil SHA-1 kunci debug (PowerShell, jalankan setelah Run pertama):
  `& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android`
  Ambil nilai di baris `SHA1:` (tanpa tulisan `SHA1:`). Setiap laptop punya SHA-1 sendiri, jadi teman tim yang menjalankan dari laptopnya perlu menambahkan SHA-1-nya di Google Cloud.
- Selama Client ID kosong, versi debug menampilkan tombol "Lewati login (hanya untuk uji)".

## Test
Unit test ada di `app/src/test`. Jalankan dari Android Studio (klik kanan folder `test` > *Run Tests*) atau `.\gradlew test`.

## Struktur
- `data/`: CatatanAsupan, Pengaturan, StatusSinkronisasi (penanda cek berkala), PenyimpananLokal (Room). Penanda sinkronisasi diubahPada, dihapusPada, tersinkron (K-10).
- `layanan/`: LayananAsupan (catat, total harian, histori, hapus, batas), LayananMenu (cari menu lokal), LayananProduk (barcode lewat Open Food Facts, label gizi lewat server), LayananAkun (login Google dan sesi), LayananSinkronisasi (antrean offline, kirim, cek berkala), KlienSinkronisasi (panggilan server sinkronisasi), AturanGabung (5 aturan gabung K-20, murni dan diuji), AturanBatas (aturan murni yang diuji).
- `assets/menu.json`: data menu contoh (nilai perkiraan, perlu diperiksa).
- `ui/`: layar Compose.

## Catatan
- Scan barcode hanya menerima EAN-13 dan UPC-A. Barcode pendek (EAN-8, UPC-E) sengaja dimatikan: potongan barcode EAN-13 yang tertutup sebagian bisa terbaca sebagai barcode pendek yang sah (uji: 8888166989399 terbaca 18821026, produk lain). Produk dengan barcode pendek tetap bisa dicatat lewat scan label gizi atau input manual. Selain itu, kode baru diterima setelah terbaca sama 3 kali berturut-turut.
- Baris versi di bawah dashboard: versi, hash commit terakhir yang mengubah folder `android` (`*` = ada perubahan belum di-commit), dan jam build.
- Nilai batas standar (`AturanBatas.BATAS_STANDAR_G`) masih sementara, menunggu sumber resmi.
- Sinkronisasi (K-20, K-21):
  - Setiap entri baru, penghapusan, dan perubahan batas disimpan lokal dulu dengan `tersinkron = false` (antrean offline), lalu dikirim tanpa menunggu. Bila gagal (tidak ada internet, server mati), data tetap di antrean dan dikirim lagi pada pemicu berikutnya. Kegagalan tidak ditampilkan ke pengguna.
  - Cek berkala berjalan setelah login (dari awal, untuk pemulihan data) dan setiap kali aplikasi dibuka atau kembali ke depan. Urutannya: kirim antrean, lalu tarik perubahan per halaman sampai habis. Penanda disimpan setelah setiap halaman. Tidak ada sinkronisasi saat aplikasi tidak dibuka (WorkManager adalah pekerjaan lanjutan).
  - Hanya satu proses berjalan pada satu waktu. Cek berkala yang datang saat proses berjalan diabaikan; pengiriman entri baru dijalankan setelah proses selesai.
  - Entri yang dihapus hanya ditandai `dihapusPada`, tidak dibuang, supaya penghapusan ikut terkirim dan tidak muncul kembali.
  - Database lokal versi 2 menambah tabel `status_sinkronisasi`. Data yang sudah ada di HP tetap (migrasi 1 ke 2).
