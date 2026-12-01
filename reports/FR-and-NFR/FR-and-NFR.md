# Functional dan Non-Functional Requirements HaiGulaKu

> Status: **DRAF untuk ditinjau kelompok.**
> Dasar: kode di branch `firestore` (folder `android/`) dan server OCR di branch `ocr-server` (folder `spike-ocr/`).
> Aturan kelompok: **yang tidak ada di kode dianggap usang dan bukan FR/NFR.** Pengecualian: tiga NFR pengujian (kinerja OCR, usabilitas, dan UU PDP) tetap dimasukkan.
> Versi sebelumnya: `reports/Kelompok_3_Requirements.pdf` (FR-01 sampai FR-09, NFR-01 sampai NFR-05).

Catatan istilah: aplikasi menghitung **karbohidrat**, bukan gula (`spec.md` bagian 1, dan semua layar aplikasi). Karena itu kata "gula" di versi PDF diganti "karbohidrat".

## 1. Perubahan dari versi PDF

| FR/NFR lama | Status | Alasan |
|---|---|---|
| FR-01 Batas harian | Tetap, menjadi FR-03 | Ada di `LayarAturBatas.kt` |
| FR-02 Cari makanan lokal | Tetap, menjadi FR-04 | Ada di `LayarCariMenu.kt`. "Saran kata otomatis" diganti: daftar hasil diperbarui setiap pengguna mengetik |
| FR-03 Porsi takaran rumah tangga | Tetap, menjadi FR-05 | Ukuran porsi menu memakai takaran rumah tangga (mis. "1 centong (100 g)") di `menu.json`, jumlah dipilih per setengah porsi |
| FR-04 Scan barcode | Tetap, menjadi FR-06 | Ada di `LayarBarcode.kt` dan `LayananProduk.kt` |
| FR-05 Scan label gizi (OCR) | Tetap, menjadi FR-07 | Ada di `LayarOcr.kt` dan server `spike-ocr` |
| FR-06 Konfirmasi dan koreksi hasil scan | Diubah, menjadi FR-08 | Angka karbohidrat hasil scan **tidak bisa dikoreksi** di kode. Pengguna menerima ("Benar, simpan") atau menolak ("Salah, foto ulang") |
| FR-07 Dashboard | Tetap, menjadi FR-10 | Ada di `LayarDashboard.kt` |
| FR-08 Peringatan | Tetap, menjadi FR-11 | Ada di `LayarDashboard.kt` |
| FR-09 Konversi ke sendok makan | **Dihapus** | Tidak ada di kode |
| — | **Baru:** FR-01, FR-02, FR-09, FR-12, FR-13, FR-14 | Login, pulihkan data, input manual, histori, hapus entri, dan sinkronisasi ada di kode tetapi belum ada di PDF |
| NFR-01 Kinerja OCR | Tetap (NFR pengujian) | Keputusan kelompok |
| NFR-02 HTTPS ke "database server" | Diubah, menjadi NFR-02 | Data dikirim ke Firebase dan server OCR, bukan ke database server sendiri |
| NFR-03 Usabilitas lansia | Tetap (NFR pengujian), menjadi NFR-06 | Keputusan kelompok |
| NFR-04 Android 8.0 | Tetap, menjadi NFR-07 | `minSdk = 26` (Android 8.0) di `app/build.gradle.kts` |
| NFR-05 UU PDP | Diubah, menjadi NFR-08 | Persetujuan tertulis (consent) dan hapus akun **tidak ada di kode**, jadi dikeluarkan dari ambang. Ditambah penyimpanan di Firebase Jakarta |
| — | **Baru:** NFR-03, NFR-04, NFR-05 | Aturan keamanan Firestore, login untuk OCR, dan pencatatan tanpa internet ada di kode |

## 2. Functional Requirements

Format: "Sebagai … saya ingin … agar …", dengan Acceptance Criteria (Given–When–Then). Kolom "Kode" menunjukkan tempat fitur itu ada.

### FR-01 Login dengan Google
Sebagai pengguna, saya ingin login satu kali dengan akun Google, agar data saya tercadangkan dan saya tidak perlu login ulang setiap membuka aplikasi.

- **AC-01a** Given pengguna belum login, When pengguna login dengan Google dan berhasil, Then aplikasi menampilkan halaman utama.
- **AC-01b** Given sesi masih berlaku, When pengguna membuka aplikasi, Then pengguna tidak diminta login lagi.
- **AC-01c** Given tidak ada internet, When pengguna mencoba login, Then pengguna diberi tahu "Tidak bisa terhubung. Periksa internet, lalu coba lagi." dan dapat mencoba lagi.

Kode: `LayarLogin.kt`, `LayananAkun.kt`

### FR-02 Pulihkan Data
Sebagai pengguna yang berganti HP, saya ingin riwayat dan batas harian saya kembali otomatis setelah login, agar saya tidak kehilangan catatan.

- **AC-02** Given akun sudah punya data di cloud, When pengguna login di HP lain, Then riwayat asupan dan batas harian tampil tanpa tindakan tambahan.

Kode: `LayananAkun.kt`, `PenyimpananFirestore.kt`

### FR-03 Mengatur batas asupan harian (dulu FR-01)
Sebagai pengguna, saya ingin memilih batas karbohidrat harian standar atau kustom, agar aplikasi dapat menilai apakah asupan saya masih dalam batas.

- **AC-03a** Given pengguna berada di pengaturan batas, When pengguna memilih batas standar atau memasukkan batas kustom lebih dari 0 sampai 1000 g lalu menyimpan, Then batas itu tersimpan dan dipakai di halaman utama.
- **AC-03b** Given pengguna memasukkan batas kustom di luar lebih dari 0 sampai 1000 g, When pengguna menyimpan, Then batas ditolak dengan pesan.

Kode: `LayarAturBatas.kt`, `AturanBatas.kt`, `LayananAsupan.kt`

Catatan: nilai batas standar di kode adalah **130 g, ditandai SEMENTARA** (`AturanBatas.BATAS_STANDAR_G`). Menurut `spec.md` bagian 4, nilainya harus diganti dari sumber resmi.

### FR-04 Mencari menu lokal (dulu FR-02)
Sebagai lansia (Pak Asdi), saya ingin mencari makanan lokal dengan mengetik namanya, agar saya dapat mengetahui kandungan karbohidratnya tanpa memakai kamera.

- **AC-04a** Given pengguna berada di halaman cari menu, When pengguna mengetik nama makanan, Then daftar hasil diperbarui setiap kali pengguna mengetik, walaupun tidak ada internet.
- **AC-04b** Given daftar hasil tampil, When pengguna memilih satu menu, Then halaman detail menampilkan ukuran porsi, karbohidrat per porsi, keterangan, dan tulisan "Nilai perkiraan."
- **AC-04c** Given tidak ada menu yang cocok, When pencarian selesai, Then muncul pesan "Menu tidak ditemukan. Coba kata lain, atau pakai input manual."

Kode: `LayarCariMenu.kt`, `LayarDetailMenu.kt`, `LayananMenu.kt`, `assets/menu.json`

Catatan: `menu.json` ditandai **"DATA CONTOH"**. Nilainya harus diperiksa terhadap sumber resmi (mis. TKPI Kemenkes) sebelum dipakai di laporan.

### FR-05 Menentukan jumlah porsi (dulu FR-03)
Sebagai lansia (Pak Asdi), saya ingin menentukan jumlah porsi dengan takaran yang saya kenal, agar saya tidak perlu menimbang makanan.

- **AC-05a** Given halaman detail menu tampil, When pengguna melihat ukuran porsi, Then ukuran porsi ditulis dalam takaran rumah tangga, misalnya "1 centong (100 g)" atau "1 piring (200 g)".
- **AC-05b** Given pengguna menekan tombol tambah atau kurang, When jumlah berubah, Then jumlah berubah per setengah porsi, dan total karbohidrat dihitung ulang.
- **AC-05c** Given total lebih dari 1000 g, When pengguna hendak menyimpan, Then tombol simpan tidak aktif dan muncul pesan untuk mengurangi jumlah porsi.

Kode: `LayarDetailMenu.kt`

### FR-06 Scan barcode produk (dulu FR-04)
Sebagai pekerja sibuk (Rani), saya ingin memindai barcode produk kemasan, agar data karbohidratnya terisi otomatis tanpa mengetik.

- **AC-06a** Given ada internet, When barcode dipindai dan produk ditemukan di Open Food Facts dengan data karbohidrat, Then aplikasi menampilkan data karbohidrat per sajian (atau per 100 g bila per sajian tidak ada).
- **AC-06b** Given produk tidak ditemukan, tidak punya data karbohidrat, atau Open Food Facts tidak merespons, When pemindaian selesai, Then aplikasi melanjutkan ke scan label gizi (FR-07).
- **AC-06c** Given tidak ada internet, When pengguna memindai barcode, Then pengguna diberi tahu dan dapat mencoba lagi.

Kode: `LayarBarcode.kt`, `LayananProduk.kt`

### FR-07 Scan label gizi (OCR) (dulu FR-05)
Sebagai pekerja sibuk (Rani), saya ingin memotret tabel informasi nilai gizi saat barcode tidak dikenali, agar jumlah karbohidratnya tetap terbaca otomatis.

- **AC-07a** Given layar kamera terbuka, When pengguna bersiap memotret, Then layar menampilkan bingkai panduan dan petunjuk "Isi bingkai dengan tabel Informasi Nilai Gizi".
- **AC-07b** Given foto berhasil dibaca server, When hasil diterima, Then aplikasi menampilkan karbohidrat total per sajian, takaran saji, dan sajian per kemasan bila terbaca.
- **AC-07c** Given karbohidrat tidak terbaca, When hasil diterima, Then pengguna diberi tahu, beserta saran perbaikan foto dari server bila ada, dan dapat mengulang foto.

Kode: `LayarOcr.kt`, `LayananProduk.kt`, server `spike-ocr/main.py`

### FR-08 Konfirmasi hasil scan (dulu FR-06, diubah)
Sebagai pengguna, saya ingin memeriksa hasil scan sebelum disimpan, agar catatan saya tidak salah akibat kesalahan pembacaan.

- **AC-08a** Given hasil scan tampil, When pengguna mengisi nama produk (boleh kosong), memilih jumlah sajian, lalu menekan "Benar, simpan", Then entri tersimpan.
- **AC-08b** Given hasil scan tampil, When pengguna menekan "Salah, foto ulang", Then pembacaan diulang.

Kode: `LayarOcr.kt` (fungsi `KonfirmasiGizi`, dipakai juga oleh scan barcode)

### FR-09 Input karbohidrat manual
Sebagai pengguna, saya ingin memasukkan jumlah karbohidrat secara langsung, agar saya tetap bisa mencatat makanan yang tidak ada di menu.

- **AC-09a** Given pengguna membuka input manual, When pengguna memasukkan angka 0 sampai 1000 g (nama makanan boleh kosong) lalu menyimpan, Then entri tersimpan. Entri 0 g boleh dicatat.
- **AC-09b** Given pengguna memasukkan angka negatif, lebih dari 1000 g, atau bukan angka, When pengguna menyimpan, Then entri ditolak dengan pesan "Isi angka 0 sampai 1000".

Kode: `LayarInputManual.kt`, `AturanBatas.kt`

### FR-10 Dashboard total harian (dulu FR-07)
Sebagai pengguna, saya ingin total karbohidrat hari ini tampil di halaman utama bersama sisanya terhadap batas, agar saya tahu posisi asupan saya kapan saja.

- **AC-10** Given pengguna telah mencatat asupan hari ini, When pengguna membuka halaman utama, Then aplikasi menampilkan total karbohidrat hari ini, batas harian, sisa sebelum batas, dan jumlah catatan hari ini.

Kode: `LayarDashboard.kt`, `LayananAsupan.kt`

### FR-11 Peringatan batas harian (dulu FR-08)
Sebagai pengguna, saya ingin diberi peringatan ketika total melebihi batas harian, agar saya segera mengurangi asupan.

- **AC-11a** Given total masih di bawah batas, When pengguna mencatat asupan yang membuat total melebihi batas, Then halaman utama berubah warna dan menampilkan "Melebihi batas harian sebanyak … g".
- **AC-11b** Given peringatan tampil, When pengguna menghapus entri sehingga total kembali di bawah batas, Then peringatan hilang.

Kode: `LayarDashboard.kt`, `AturanBatas.kt`

### FR-12 Melihat histori
Sebagai pengguna, saya ingin melihat riwayat asupan, agar saya bisa memeriksa apa saja yang sudah saya catat.

- **AC-12** Given pengguna membuka histori, When daftar tampil, Then entri dikelompokkan per tanggal (terbaru di atas) beserta total per tanggal, dan setiap entri menampilkan nama makanan, jumlah karbohidrat, dan sumber input.

Kode: `LayarHistori.kt`

### FR-13 Menghapus entri
Sebagai lansia, saya ingin menghapus entri yang salah dengan konfirmasi terlebih dahulu, agar saya tidak menghapus catatan secara tidak sengaja.

- **AC-13a** Given pengguna menekan tombol hapus pada satu entri, When dialog "Hapus catatan ini?" tampil dan pengguna menekan "Hapus", Then entri terhapus, lalu total dan halaman utama diperbarui.
- **AC-13b** Given dialog konfirmasi tampil, When pengguna menekan "Batal", Then entri tetap ada.
- **AC-13c** Given entri sudah dihapus, When pengguna membuka aplikasi di HP lain dengan akun yang sama, Then entri itu tidak muncul lagi.

Kode: `LayarHistori.kt`, `PenyimpananFirestore.kt`

### FR-14 Sinkronisasi otomatis
Sebagai pengguna dengan lebih dari satu HP, saya ingin catatan saya tercadangkan dan sama di semua HP, tanpa menekan tombol apa pun.

- **AC-14a** Given ada internet, When pengguna mencatat, menghapus, atau mengubah batas, Then perubahan dikirim ke cloud otomatis.
- **AC-14b** Given tidak ada internet, When pengguna mencatat, Then pencatatan tetap berhasil dan dikirim saat online.
- **AC-14c** Given aplikasi terbuka di HP lain dan ada internet, When perubahan sampai di cloud, Then HP lain menerima perubahan itu tanpa pemberitahuan.

Kode: `HaiGulaKuApp.kt` (cache offline), `PenyimpananFirestore.kt`

## 3. Non-Functional Requirements

Format: Subjek, Kondisi, Ukuran, Ambang, Cara Uji.

### NFR-01 Produk – Kinerja: waktu OCR (NFR pengujian, tidak berubah)
- **Subjek:** fitur scan label gizi (OCR)
- **Kondisi:** koneksi internet 4G dengan foto label gizi yang jelas
- **Ukuran:** waktu dari foto dikirim sampai data karbohidrat tampil
- **Ambang:** persentil ke-95 (p95) ≤ 3 detik
- **Cara uji:** uji kinerja otomatis (misalnya JMeter atau Locust) dengan 50 sampel gambar label gizi secara bersamaan selama 15 menit

### NFR-02 Produk – Keamanan: enkripsi saat data dikirim (diperbarui)
- **Subjek:** data asupan, batas harian, dan foto label gizi
- **Kondisi:** saat data dikirim dari aplikasi ke Firebase dan ke server OCR
- **Ukuran:** protokol enkripsi data in-transit
- **Ambang:** seluruh komunikasi memakai HTTPS (TLS 1.2 atau lebih tinggi). Alamat server OCR diisi dengan `https://` (`app/build.gradle.kts`)
- **Cara uji:** pemeriksaan lalu lintas jaringan (misalnya Wireshark) untuk memastikan tidak ada data teks asli (plain text) yang terlihat

### NFR-03 Produk – Keamanan: setiap akun hanya mengakses datanya sendiri (baru)
- **Subjek:** data asupan dan batas harian di cloud (Firebase)
- **Kondisi:** pengguna yang sudah login, termasuk yang menulis langsung ke cloud tanpa lewat aplikasi
- **Ukuran:** permintaan yang ditolak aturan keamanan (`android/firestore.rules`)
- **Ambang:** 100% ditolak untuk:
  - membaca, menulis, atau menghapus data akun lain
  - mengubah entri yang sudah ada (entri hanya bisa dibuat dan dihapus)
  - entri dengan karbohidrat di luar 0 sampai 1000 g, nama makanan lebih dari 100 huruf, sumber selain barcode/ocr/menu/manual, atau field yang tidak diizinkan
  - batas dengan jenis selain standar atau kustom, atau batas kustom di luar lebih dari 0 sampai 1000 g
- **Cara uji:** test aturan keamanan dengan dua akun uji. Akun A mencoba membaca dan menulis data akun B, mengubah entri, dan menulis data yang melanggar setiap batas di atas. Semua harus ditolak, dan tulisan yang sah harus diterima

### NFR-04 Produk – Keamanan: OCR hanya untuk pengguna yang login (baru)
- **Subjek:** server OCR (`POST /ocr`)
- **Kondisi:** permintaan pembacaan label gizi
- **Ukuran:** permintaan tanpa login Google yang sah, dan ukuran foto
- **Ambang:** 100% permintaan tanpa header login, dengan bukti login palsu atau kedaluwarsa, atau dengan email Google yang belum terverifikasi ditolak (401). Foto lebih dari 6 MB ditolak (413) (`spike-ocr/main.py`)
- **Cara uji:** kirim permintaan OCR tanpa header login, dengan bukti login palsu, dan dengan foto lebih dari 6 MB. Semua harus ditolak dengan kode di atas

### NFR-05 Produk – Ketersediaan: pencatatan tanpa internet (baru)
- **Subjek:** cari menu, input manual, histori, hapus entri, dan total harian
- **Kondisi:** HP tanpa internet (mode pesawat)
- **Ukuran:** fitur yang tetap berfungsi, dan perubahan yang terkirim setelah online
- **Ambang:** semua fitur di atas berfungsi tanpa internet; setelah online, semua perubahan yang dibuat saat offline tercadangkan tanpa ada yang hilang (cache offline Firestore di `HaiGulaKuApp.kt`)
- **Cara uji:** aktifkan mode pesawat, catat beberapa entri lewat cari menu dan input manual, hapus satu entri, lalu matikan mode pesawat. Periksa di HP kedua dengan akun yang sama bahwa semua perubahan sampai

### NFR-06 Produk – Usabilitas: pencarian oleh lansia (NFR pengujian, dulu NFR-03)
- **Subjek:** fitur cari menu makanan lokal
- **Kondisi:** digunakan oleh pengguna lansia (persona Pak Asdi, 60 tahun ke atas) pada percobaan pertama
- **Ukuran:** tingkat keberhasilan tugas dan waktu pencarian
- **Ambang:** ≥ 90% pengguna berhasil menemukan menu makanan lokal dan mencatat porsi tanpa bantuan dalam waktu ≤ 2 menit
- **Cara uji:** usability testing langsung pada 10 responden lansia dengan skenario mencari "Nasi Gudeg"

### NFR-07 Organisasi – Operasional: versi Android (dulu NFR-04)
- **Subjek:** aplikasi HaiGulaKu (Android)
- **Kondisi:** dijalankan di smartphone pengguna
- **Ukuran:** kompatibilitas versi sistem operasi
- **Ambang:** berjalan stabil tanpa crash pada Android 8.0 (Oreo, API 26) ke atas (`minSdk = 26` di `app/build.gradle.kts`)
- **Cara uji:** pengujian di emulator atau perangkat fisik Android 8.0 sampai versi terbaru

### NFR-08 Eksternal – Hukum dan Regulasi: UU PDP (NFR pengujian, dulu NFR-05, diperbarui)
- **Subjek:** penyimpanan dan pemrosesan data pribadi dan data kesehatan pengguna
- **Kondisi:** aplikasi dipakai di Indonesia. Data disimpan di Firebase (layanan Google), terpisah per akun. Server OCR tidak menyimpan data pengguna
- **Ukuran:** kepatuhan terhadap UU No. 27 Tahun 2022 tentang Pelindungan Data Pribadi
- **Ambang:**
  - data cloud disimpan di Indonesia: Firestore di asia-southeast2 (Jakarta) (`android/README.md`)
  - isi entri yang dihapus pengguna tidak lagi tersimpan di cloud (entri dihapus seluruhnya, tanpa tanda terhapus)
  - setiap akun hanya bisa mengakses datanya sendiri (NFR-03)
- **Cara uji:** audit di konsol Firebase: periksa lokasi database, lalu hapus satu entri di aplikasi dan pastikan entri itu tidak ada lagi di database

## 4. Hal yang perlu didiskusikan kelompok

| No | Hal | Keterangan |
|---|---|---|
| 1 | Nilai batas standar 130 g | Di kode ditandai SEMENTARA. Perlu sumber resmi (`spec.md` bagian 4) |
| 2 | Data menu | `menu.json` ditandai DATA CONTOH. Perlu diperiksa terhadap sumber resmi (mis. TKPI Kemenkes) |
| 3 | Persetujuan pengguna (consent) dan hapus akun | Ada di NFR-05 versi PDF, tetapi tidak ada di kode, jadi dikeluarkan. Bila tetap diminta dosen, perlu dibuat di kode |
| 4 | Konversi ke sendok makan | Ada di FR-09 versi PDF dan in-scope no. 9, tetapi tidak ada di kode, jadi dihapus. Visi Produk (bagian 1.5) perlu disesuaikan |
| 5 | Panjang nama makanan | Layar input manual dan konfirmasi scan membatasi 60 huruf, sedangkan aturan keamanan dan `AturanBatas.MAKS_NAMA` membatasi 100 huruf. Tidak salah, tetapi berbeda |
