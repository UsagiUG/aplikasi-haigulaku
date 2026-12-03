# Sumber data menu dan batas standar

Dokumen ini mencatat sumber angka di `menu.csv` dan usulan nilai batas standar karbohidrat harian.

## Daftar sumber

| Kode | Sumber | Penerbit, tahun | Lokasi | Diakses |
|---|---|---|---|---|
| `TKPI` | Tabel Komposisi Pangan Indonesia 2017 (ISBN 978-602-416-407-2) | Direktorat Gizi Masyarakat, Ditjen Kesehatan Masyarakat, Kementerian Kesehatan RI, 2018 | `data/sumber/tabel komposisi pangan.pdf` di repo resmi | 30 November 2026 |
| `PNPK-DM` | Pedoman Nasional Pelayanan Kedokteran Tata Laksana Diabetes Melitus Tipe 2 Dewasa, lampiran Keputusan Menteri Kesehatan Nomor HK.01.07/MENKES/603/2020 | Kementerian Kesehatan RI, 2020 | https://keslan.kemkes.go.id/unduhan/fileunduhan_1610340996_61925.pdf | 30 November 2026 |
| `AKG` | Peraturan Menteri Kesehatan Nomor 28 Tahun 2019 tentang Angka Kecukupan Gizi yang Dianjurkan untuk Masyarakat Indonesia | Kementerian Kesehatan RI, 2019 | https://jdih.kemkes.go.id (PDF belum berhasil diunduh) | belum dibaca |

Catatan:
- Semua angka karbohidrat di `menu.csv` berasal dari kolom **KH** (karbohidrat, gram per 100 gram BDD atau bagian yang dapat dimakan) di TKPI. Tidak ada angka dari sumber lain.
- `PNPK-DM` hanya dipakai untuk bagian "Batas standar". Sampul PDF bertanda "RANCANGAN", jadi periksa apakah ada versi final.

## Asal angka setiap menu

Halaman adalah nomor halaman berkas PDF TKPI (yang tampil di pembaca PDF), bukan nomor yang tercetak.

| Nama di menu.csv | Kode TKPI | Nama di TKPI | Halaman PDF | KH per 100 g | Porsi |
|---|---|---|---|---|---|
| Nasi putih | AP001 | Nasi | 17 | 39.8 | 1 piring (150 g) |
| Nasi merah | AP005 | Beras merah, nasi | 17 | 32.5 | 1 piring (150 g) |
| Nasi tim | AP002 | Nasi tim | 17 | 26.0 | 1 mangkuk (150 g) |
| Nasi gurih | AP090 | Nasi gurih | 20 | 26.0 | 1 piring (150 g) |
| Nasi rames | AP092 | Nasi rames | 20 | 19.1 | 1 piring (250 g) |
| Ketupat ketan | AP014 | Ketan, ketupat | 17 | 38.6 | 1 buah (100 g) |
| Ketoprak | AP060 | Ketoprak | 19 | 13.0 | 1 piring (250 g) |
| Roti putih | AP024 | Roti putih | 18 | 50.0 | 1 lembar (25 g) |
| Mi basah | AP021 | Mi basah | 18 | 14.0 | 1 piring (150 g) |
| Mie ayam | AP085 | Mie ayam | 20 | 10.5 | 1 mangkuk (250 g) |
| Mie bakso | AP086 | Mie bakso | 20 | 16.4 | 1 mangkuk (300 g) |
| Jagung rebus | AP010 | Jagung muda, rebus | 17 | 30.3 | 1 tongkol (100 g) |
| Singkong kukus | BP008 | Ketela pohon/singkong kukus | 23 | 36.4 | 1 potong (100 g) |
| Ubi jalar kukus | BP011 | Ubi jalar, kuning, kukus | 23 | 23.8 | 1 buah sedang (100 g) |
| Tempe goreng | CP083 | Tempe pasar goreng | 33 | 7.8 | 1 potong (25 g) |
| Tahu goreng | CP062 | Tahu goreng | 32 | 2.5 | 1 potong (50 g) |
| Telur dadar | HP001 | Telur ayam, dadar, masakan | 64 | 1.4 | 1 butir (60 g) |
| Kalio telur | HP007 | Kalio telur, masakan | 64 | 9.7 | 1 porsi (75 g) |
| Kalio ayam | FP049 | Kalio ayam, masakan | 53 | 4.4 | 1 potong (75 g) |
| Rendang sapi | FP062 | Rendang sapi, masakan | 54 | 7.8 | 1 potong (50 g) |
| Ayam goreng | FP024 | Ayam goreng kalasan, paha | 52 | 1.3 | 1 potong (75 g) |
| Gulai kambing | FP047 | Gulai kambing | 53 | 6.2 | 1 mangkuk (150 g) |
| Rawon | FP061 | Rawon, masakan | 54 | 4.0 | 1 mangkuk (200 g) |
| Soto betawi | FP076 | Soto betawi, masakan | 55 | 11.5 | 1 mangkuk (250 g) |
| Soto padang | FP080 | Soto padang, masakan | 55 | 11.0 | 1 mangkuk (250 g) |
| Pepes ikan mas | GP019 | Ikan Mas pepes | 60 | 11.8 | 1 potong (100 g) |
| Martabak telur | AP082 | Martabak mesir | 20 | 45.0 | 1 potong (50 g) |
| Gado-gado | DP031 | Gado-gado | 42 | 21.0 | 1 piring (200 g) |
| Sayur asem | DP047 | Sayur asem | 42 | 5.0 | 1 mangkuk (150 g) |
| Gudeg | DP032 | Gudeg, sayur | 42 | 16.0 | 1 porsi (100 g) |
| Karedok | DP037 | Karedok, sayur | 42 | 14.1 | 1 piring (150 g) |
| Rujak cingur | DP046 | Rujak cingur | 42 | 8.0 | 1 piring (200 g) |
| Cap cai | DP030 | Cap cai, sayur | 42 | 4.2 | 1 piring (150 g) |
| Sayur sop | DP053 | Sayur sop | 43 | 1.0 | 1 mangkuk (150 g) |
| Pelecing kangkung | DP044 | Pelecing kangkung | 42 | 10.0 | 1 piring (100 g) |
| Bakwan | AP031 | Bakwan | 18 | 39.0 | 1 buah (40 g) |
| Pastel | AP096 | Pastel | 20 | 42.4 | 1 buah (50 g) |
| Kerupuk udang | BP045 | Kerupuk udang goreng | 25 | 68.5 | 1 buah (10 g) |
| Keripik singkong | BP037 | Keripik singkong | 24 | 72.0 | 1 genggam (25 g) |
| Klepon | AP058 | Kelepon, kue | 19 | 41.8 | 3 buah (45 g) |
| Apem | AP028 | Apem, kue | 18 | 33.9 | 1 buah (40 g) |
| Onde-onde | AP094 | Onde-onde | 20 | 57.9 | 1 buah (40 g) |
| Lupis ketan | AP079 | Lupis ketan | 20 | 34.5 | 1 potong (50 g) |
| Kue lumpur | AP072 | Kue lumpur | 20 | 44.1 | 1 buah (40 g) |
| Getuk singkong | BP029 | Getuk singkong | 24 | 47.4 | 1 potong (50 g) |
| Tapai singkong | BP063 | Tapai singkong | 26 | 40.2 | 1 potong (50 g) |
| Pisang ambon | ER074 | Pisang ambon, segar | 47 | 24.3 | 1 buah (100 g) |
| Jeruk manis | ER039 | Jeruk manis, segar | 45 | 11.2 | 1 buah (100 g) |
| Apel | ER004 | Apel, segar | 44 | 14.9 | 1 buah (100 g) |
| Mangga | ER054 | Mangga, segar | 46 | 12.3 | 1 potong (100 g) |
| Pepaya | ER073 | Pepaya, segar | 47 | 12.2 | 1 potong (100 g) |
| Semangka | ER105 | Semangka, segar | 48 | 6.9 | 1 potong (150 g) |
| Nanas | ER070 | Nanas, segar | 46 | 9.9 | 1 potong (100 g) |
| Salak | ER101 | Salak, segar | 48 | 20.9 | 2 buah (60 g) |
| Susu sapi | JR006 | Susu sapi, segar | 65 | 4.3 | 1 gelas (200 g) |
| Susu kedelai | CP060 | Susu kedelai | 32 | 5.0 | 1 gelas (200 g) |
| Susu kental manis | JP007 | Susu kental manis | 65 | 55.0 | 1 sendok makan (20 g) |
| Gula pasir | MP007 | Gula putih | 67 | 94.0 | 1 sendok teh (5 g) |
| Es krim | JP001 | Es krim | 65 | 20.6 | 1 cup (60 g) |
| Sirup | MP014 | Sirup | 67 | 55.0 | 2 sendok makan (30 g) |

## Berat porsi: semuanya perkiraan

TKPI tidak memuat ukuran rumah tangga atau berat porsi. Karena itu, **semua nilai `porsi_gram` di `menu.csv` adalah perkiraan**, belum dari sumber resmi. Berat porsi buah dihitung dari bagian yang dimakan (tanpa kulit dan biji).

Bila ada sumber resmi ukuran rumah tangga (misalnya daftar bahan makanan penukar Kemenkes), ganti angka `porsi_gram` lalu hitung ulang `karbohidrat_per_porsi` = `porsi_gram` × `karbohidrat_per_100g` ÷ 100, dibulatkan 1 angka desimal.

## Menu yang tidak ada di TKPI

Menu berikut umum dimakan, tetapi tidak ditemukan di TKPI dengan nama itu, sehingga tidak dimasukkan ke `menu.csv`:

nasi goreng, nasi uduk, lontong, bubur ayam, pisang goreng, kolak, perkedel, opor ayam, sayur lodeh, lemper, bakso (tanpa mi), teh manis, es jeruk, kopi susu. TKPI memuat "Nasi gemuk" (AP089) yang disebut mirip nasi uduk, tetapi tidak dimasukkan karena namanya berbeda.

Untuk teh manis atau kopi manis, pengguna bisa mencatat **Gula pasir** per sendok teh. Bila menu di atas ingin dimasukkan, cari di panganku.org atau sumber resmi lain, lalu catat di daftar sumber.

## Angka TKPI yang janggal

- **Pepaya, segar (ER073)**: lemak tertulis 12,0 g, padahal energinya hanya 46 kkal. Kemungkinan salah ketik di kolom lemak. Angka KH 12,2 tetap dipakai, tetapi sebaiknya dicek ke panganku.org.
- **Mi kering (AP022)**: KH tertulis 6,3 g per 100 g, terlalu rendah untuk bahan kering. Menu ini tidak dimasukkan.
- **Martabak mesir (AP082)**: KH 45,0 g per 100 g, cukup tinggi untuk martabak telur. Angka sesuai TKPI, tetapi sebaiknya dicek.

## Batas standar

Spec bagian 4 menulis bahwa tidak ada satu angka baku untuk karbohidrat, jadi nilai standar ditentukan dari sumber resmi. Bagian ini berisi **usulan**. **Galih yang memutuskan.** Aplikasi tetap menampilkan saran berkonsultasi dengan tenaga kesehatan.

### Kandidat dari sumber resmi

1. **PNPK-DM (KMK HK.01.07/MENKES/603/2020)**, bagian "Kebutuhan karbohidrat" (sekitar halaman 25 dokumen; periksa nomor halaman di PDF):
   - "Karbohidrat yang direkomendasikan per hari pada pasien diabetes dewasa tidak kurang dari 130 gram".
   - Persentase karbohidrat "minimal 45%" dari total energi harian dan "dapat saja mencapai 65% dari total energi".
   - Asupan sukrosa kurang dari 5% total asupan karbohidrat.
   - Kebutuhan energi dengan rumus praktis: "25-30 kkal/kg BB/hari pada pasien dengan aktivitas rendah". Berat badan ideal = 90% × (tinggi badan dalam cm − 100) × 1 kg.
2. **AKG (Permenkes 28/2019)**: [TANYA GALIH] PDF belum bisa diunduh dari lingkungan kerja ini. Salin angka kecukupan energi dan karbohidrat untuk kelompok umur 30–49, 50–64, 65–80, dan 80+ tahun (laki-laki dan perempuan), beserta nomor halamannya.
3. **Pedoman PERKENI 2021** (Pedoman Pengelolaan dan Pencegahan Diabetes Melitus Tipe 2 Dewasa di Indonesia): [TANYA GALIH] dokumen aslinya belum dibaca. Artikel Kemenkes yang mengutip pedoman ini menyebut karbohidrat 45–65% dari total energi (https://keslan.kemkes.go.id/view_artikel/2108/terapi-nutrisi-medis-pada-diabetes-melitus-tipe-2-series-1, diakses 30 November 2026). Kutip langsung dari pedomannya bila akan dipakai.

### Usulan angka: 150 gram per hari

Perhitungan dengan PNPK-DM:
- Asumsi pengguna: dewasa atau lansia, tinggi badan 160 cm, aktivitas rendah.
- Berat badan ideal = 90% × (160 − 100) × 1 kg = 54 kg.
- Kebutuhan energi = 25 kkal × 54 kg = 1.350 kkal per hari (batas bawah aktivitas rendah).
- Karbohidrat 45% × 1.350 kkal = 607,5 kkal. Dengan 4 kkal per gram karbohidrat (faktor umum, sumbernya belum dikutip), hasilnya 151,9 gram, dibulatkan ke bawah menjadi **150 gram**.

Alasan:
- 150 gram memakai batas bawah persentase (45%) dan kebutuhan energi terendah (25 kkal/kg), sehingga cocok sebagai batas peringatan yang hati-hati.
- 150 gram tetap di atas minimum 130 gram dari PNPK-DM. Nilai sementara di aplikasi Android sekarang (130 gram) sama dengan angka minimum itu, padahal PNPK-DM menyebutnya "tidak kurang dari", bukan batas atas.
- Kebutuhan tiap orang berbeda (tinggi, berat, aktivitas). Karena itu, pengguna tetap bisa mengatur batasnya sendiri.
