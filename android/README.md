# Aplikasi Android HaiGulaKu

Kotlin + Jetpack Compose, penyimpanan lokal Room. Spesifikasi: `software-requirements/spec.md`.

## Menjalankan
1. Android Studio: **File > Open**, pilih folder `android` ini (bukan folder repo).
2. Tunggu *Gradle sync* selesai (pertama kali beberapa menit).
3. Sambungkan HP (USB debugging aktif), pilih HP di daftar perangkat, tekan **Run**.

## Pengaturan (gradle.properties)
- `haigulaku.serverUrl`: alamat server (spike-ocr di Azure), tanpa garis miring di akhir. Dipakai untuk login dan OCR.
- `haigulaku.googleClientIdWeb`: Client ID Web Google, sama dengan `GOOGLE_CLIENT_ID` di server. Selain itu, Google Cloud perlu client bertipe Android dengan paket `com.haigulaku.app` dan SHA-1 kunci debug laptop.
- Cara mengambil SHA-1 kunci debug (PowerShell, jalankan setelah Run pertama):
  `& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android`
  Ambil nilai di baris `SHA1:` (tanpa tulisan `SHA1:`). Setiap laptop punya SHA-1 sendiri, jadi teman tim yang menjalankan dari laptopnya perlu menambahkan SHA-1-nya di Google Cloud.
- Selama Client ID kosong, versi debug menampilkan tombol "Lewati login (hanya untuk uji)".

## Test
Unit test ada di `app/src/test`. Jalankan dari Android Studio (klik kanan folder `test` > *Run Tests*) atau `.\gradlew test`.

## Struktur
- `data/`: CatatanAsupan, Pengaturan, PenyimpananLokal (Room). Penanda sinkronisasi diubahPada, dihapusPada, tersinkron (K-10).
- `layanan/`: LayananAsupan (catat, total harian, histori, hapus, batas), LayananMenu (cari menu lokal), LayananProduk (barcode lewat Open Food Facts, label gizi lewat server), LayananAkun (login Google dan sesi), LayananSinkronisasi (antarmuka, belum aktif), AturanBatas (aturan murni yang diuji).
- `assets/menu.json`: data menu contoh (nilai perkiraan, perlu diperiksa).
- `ui/`: layar Compose.

## Catatan
- Nilai batas standar (`AturanBatas.BATAS_STANDAR_G`) masih sementara, menunggu sumber resmi.
- Sinkronisasi belum aktif (menunggu spike-sync). Entri yang dihapus hanya ditandai `dihapusPada`, tidak dibuang, supaya penghapusan bisa dikirim ke server nanti.
