# HaiGulaku untuk Android (Capacitor)

Aplikasi web yang sama dibungkus menjadi APK. Data tetap di ponsel dan terenkripsi PIN. Target: Android 8.0 ke atas (minSdk 26, NFR-04).

## Yang dibutuhkan
- Node.js LTS dan **Android Studio** (membawa Android SDK dan JDK sendiri).
- Ponsel Android (USB debugging aktif) atau emulator dari Android Studio.

## Langkah pertama kali (di folder proyek)
```
npm install
npm test
npm run android:add
npm run android:open
```
- `android:add`: build web, membuat folder `android/`, mengatur minSdk 26, izin kamera, dan sinkronisasi.
- `android:open`: membuka proyek di Android Studio. Jika gagal (Windows tidak menemukan Android Studio), buka Android Studio sendiri, pilih **Open**, lalu pilih folder `android` di dalam proyek.

## Di Android Studio
1. Tunggu **Gradle sync** selesai (pertama kali bisa 5 sampai 15 menit dan mengunduh banyak file). Jika muncul tawaran "Update Gradle/AGP", setujui.
2. Pilih perangkat di bar atas: ponsel yang tersambung atau emulator (Device Manager, buat Pixel dengan Android 13 ke atas).
3. Tekan tombol **Run** (segitiga hijau).

### Ponsel asli
Pengaturan, Tentang ponsel, ketuk **Nomor versi** 7 kali, lalu Opsi pengembang, aktifkan **Debugging USB**. Sambungkan kabel data dan izinkan debugging di ponsel.

## Setelah mengubah kode web
```
npm run android:sync
```
lalu Run lagi dari Android Studio.

## Membuat file APK
Android Studio: **Build, Build Bundle(s)/APK(s), Build APK(s)**. Hasilnya ada di `android/app/build/outputs/apk/debug/`.

## Masalah umum
- **Gradle sync gagal / lambat di drive M:** pindahkan proyek ke `C:\` lalu ulangi.
- **Kamera tidak muncul:** izinkan kamera saat diminta, atau Pengaturan, Aplikasi, HaiGulaku, Izin.
- **Konten tertutup status bar:** kabari pengembang beserta screenshot.
- **OCR lambat di ponsel:** wajar, OCR berjalan di perangkat dan butuh internet saat pertama kali (unduh data bahasa).
