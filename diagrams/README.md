# Diagram HaiGulaku

Folder ini berisi diagram UML aplikasi HaiGulaku. Gambar setiap diagram ada di folder `img/`, dikelompokkan berdasarkan jenis diagram.

## Use Case Diagram

Use case diagram menggambarkan fitur apa saja yang dapat digunakan oleh pengguna aplikasi HaiGulaku.

**Aktor:**
- **User**: pengguna aplikasi.
- **Google**: layanan eksternal untuk login.

**Use case utama:**
- **Login dengan Google**: wajib dilakukan satu kali saat pertama memakai aplikasi. Jika akun sudah punya data sebelumnya, pengguna dapat **Pulihkan Data**.
- **Catat Asupan Karbohidrat (gula)**: inti aplikasi. Pencatatan dapat dilakukan dengan tiga cara:
  - **Scan Barcode Produk**. Data kandungan gizi produk diambil dari database Open Food Facts (OFF). Jika barcode tidak ditemukan atau pengambilan data gagal, pengguna dapat beralih ke **Scan Label Gizi (OCR)**.
  - **Cari Menu** makanan.
  - **Input Karbohidrat Manual**.
- **Lihat Peringatan Batas**: muncul jika asupan melebihi batas harian.
- **Lihat Dashboard Total Harian**: melihat total asupan hari ini.
- **Lihat Histori Asupan**: melihat riwayat pencatatan. Dari sini pengguna dapat memilih **Hapus Entri Histori**.
- **Atur Batas Asupan Harian**: menentukan batas asupan per hari.
- **Sinkronkan Data**: berjalan otomatis setelah pencatatan, penghapusan, atau perubahan batas, tanpa dipicu langsung oleh pengguna.

Pengguna dapat membatalkan proses dan kembali ke halaman utama kapan saja.
## Activity Diagram

Activity diagram menggambarkan alur langkah demi langkah dari setiap fitur aplikasi. File gambarnya ada di folder `img/activity/`.

### Alur Utama
File: `act4-utama.png`

Gambaran besar alur penggunaan aplikasi HaiGulaku:
1. Pengguna melakukan login.
2. Sistem menampilkan halaman utama beserta total karbohidrat hari ini dan status batas.
3. Pengguna memilih salah satu menu:
   - **Catat Asupan**: pengguna memilih metode input, yaitu Scan Barcode, Cari Menu, atau input jumlah karbohidrat secara manual. Data kemudian disimpan ke riwayat dan total harian diperbarui. Jika total melebihi batas, sistem memberi peringatan. Setelah itu data disinkronkan.
   - **Lihat Histori**: pengguna melihat riwayat asupan dan dapat menghapus entri.
   - **Atur Batas**: pengguna memilih batas standar atau kustom, lalu sistem menyimpan batas dan menyinkronkan data.
4. Alur selesai.

Aksi Login, Scan Barcode, Cari Menu, Histori dan Hapus, serta Sinkronkan Data memiliki activity diagram tersendiri.

### Baca Label Gizi (OCR)
File: `act4-baca-label.png`

Alur ketika pengguna memotret label gizi pada kemasan produk:
1. Pengguna mengambil foto label gizi.
2. Sistem memeriksa koneksi internet. Jika tidak ada internet, sistem memberi tahu pengguna dan pengguna harus mengambil foto ulang.
3. Jika ada internet, foto dikirim untuk dikenali.
4. Jika label **berhasil dibaca**, sistem menampilkan hasil pembacaan, pengguna memilih jumlah porsi, lalu mengonfirmasi hasil dan jumlah porsi tersebut.
5. Jika label **gagal dibaca**, sistem memberi tahu bahwa pembacaan gagal.
6. Selama hasil belum dikonfirmasi, pengguna kembali ke langkah pengambilan foto.
7. Setelah hasil dikonfirmasi, sistem menghitung jumlah karbohidrat, dan alur selesai.

### Login
File: `act4-login.png`

Alur ketika pengguna masuk ke aplikasi:
1. Sistem memeriksa apakah pengguna sudah login dan sesinya masih berlaku. Jika ya, pengguna langsung masuk tanpa login ulang.
2. Jika belum, sistem meminta pengguna login dengan Google.
3. Sistem memeriksa koneksi internet. Jika tidak ada internet, sistem memberi tahu pengguna.
4. Jika ada internet, sistem melakukan autentikasi dengan Google. Jika gagal, sistem memberi tahu bahwa login gagal.
5. Selama login belum berhasil, pengguna kembali diminta login dengan Google.
6. Setelah login berhasil, jika akun sudah memiliki data sebelumnya, sistem memulihkan data tersebut.
7. Alur selesai.

### Scan Barcode
File: `act4-scan-barcode.png`

Alur ketika pengguna mencatat asupan dengan memindai barcode produk:
1. Pengguna memindai barcode produk.
2. Sistem memeriksa koneksi internet. Jika tidak ada internet, sistem memberi tahu pengguna dan pengguna harus memindai ulang.
3. Jika ada internet, sistem mencari produk di database Open Food Facts.
4. Jika produk **ditemukan dan memiliki data karbohidrat**, sistem menampilkan info karbohidrat, pengguna memilih jumlah porsi dan mengonfirmasi, lalu sistem menghitung karbohidrat.
5. Jika produk **tidak ditemukan atau tidak memiliki data karbohidrat**, pengguna beralih ke fitur Baca Label Gizi (lihat bagian Baca Label Gizi).
6. Alur selesai.

### Cari Menu
File: `act4-cari-menu.png`

Alur ketika pengguna mencatat asupan dengan mencari menu makanan:
1. Pengguna memasukkan kata kunci.
2. Sistem mencari menu yang sesuai. Jika tidak ada hasil, sistem memberi tahu bahwa menu tidak ditemukan dan pengguna dapat mencari ulang.
3. Jika ada hasil, sistem menampilkan daftar menu dan pengguna memilih salah satu menu.
4. Sistem menampilkan detail menu, lalu pengguna memilih jumlah (porsi atau gram) dan mengonfirmasi.
5. Sistem menghitung jumlah karbohidrat, dan alur selesai.

### Histori dan Hapus
File: `act4-histori-hapus.png`

Alur ketika pengguna menghapus entri dari riwayat asupan:
1. Sistem menampilkan histori asupan.
2. Pengguna memilih entri yang ingin dihapus, lalu mengonfirmasi penghapusan.
3. Sistem menghapus entri tersebut.
4. Sistem memperbarui total harian dan dashboard.
5. Sistem menyinkronkan data, dan alur selesai.

### Sinkronkan Data
File: `act4-sinkronisasi.png`

Alur pencadangan data ke server. Alur ini berjalan otomatis, tidak dipicu langsung oleh pengguna:
1. Sistem memeriksa apakah ada data yang belum dicadangkan. Jika tidak ada, alur langsung selesai.
2. Jika ada, sistem memeriksa koneksi internet. Jika tidak ada internet, sinkronisasi ditunda sampai perangkat kembali online.
3. Jika ada internet, sistem mengirim data ke server.
4. Jika server **menerima** data, sistem menandai data tersebut sudah dicadangkan.
5. Jika server **tidak menerima** data, sistem akan mencoba lagi nanti.
6. Alur selesai.

## Class Diagram
File: `img/class/class-catatan.png`

Class diagram menggambarkan struktur class pada aplikasi HaiGulaku beserta hubungan antar-class. Class dikelompokkan menjadi empat bagian: Domain, Aplikasi, Server, dan Eksternal. Garis putus-putus berpanah menunjukkan bahwa sebuah class menggunakan class lain.

### Domain
Berisi class data utama aplikasi:
- **Akun**: data akun pengguna (ID Google dan email). Satu akun **mencatat** banyak CatatanAsupan dan **memiliki** satu Pengaturan.
- **CatatanAsupan**: satu entri asupan, berisi tanggal, nama makanan, jumlah karbohidrat, sumber input, waktu diubah/dihapus, dan status sinkronisasi.
- **SumberInput** (enum): cara asupan dicatat, yaitu `BARCODE`, `OCR`, `MENU`, atau `MANUAL`.
- **Pengaturan**: batas asupan harian pengguna, berisi jenis batas, nilai batas, dan status sinkronisasi.
- **JenisBatas** (enum): `STANDAR` atau `KUSTOM`.
- **Menu**: data menu makanan, berisi nama, kandungan karbohidrat, ukuran porsi, dan keterangan.
- **DataGiziSementara**: data gizi hasil scan barcode atau baca label, sebelum dikonfirmasi pengguna.

### Aplikasi
Berisi layanan yang berjalan di perangkat pengguna:
- **LayananAsupan**: layanan inti untuk mencatat asupan, menghitung karbohidrat, mengambil histori, menghapus entri, menghitung total harian, memeriksa apakah melebihi batas, dan mengatur batas.
- **LayananMenu**: mencari menu berdasarkan kata kunci.
- **LayananProduk**: mengambil data produk berdasarkan barcode (melalui Open Food Facts) dan membaca label gizi dari foto (melalui LayananOCR di server).
- **LayananSinkronisasi**: menyinkronkan data ke server dan memulihkan data.
- **LayananAkun**: menangani login dan memperbarui sesi (melalui Google dan LayananAkun di server).
- **PenyimpananLokal**: menyimpan data di perangkat, seperti entri asupan, menu, dan pengaturan, termasuk entri yang belum dicadangkan.

### Server
Berisi layanan yang berjalan di server:
- **LayananOCR**: membaca label gizi dari foto.
- **LayananAkun**: memverifikasi login pengguna.
- **LayananSinkronisasi**: menerima entri dan pengaturan dari aplikasi, serta mengirim kembali data akun saat pemulihan data.
- **PenyimpananServer**: menyimpan akun, entri asupan, dan pengaturan di server.

### Eksternal
Layanan pihak luar yang digunakan aplikasi:
- **Google**: untuk autentikasi dan verifikasi login.
- **Open Food Facts**: untuk mencari data produk berdasarkan barcode.

## Sequence Diagram

Sequence diagram menggambarkan urutan komunikasi antara pengguna dan layanan-layanan aplikasi (di perangkat, di server, dan layanan eksternal) untuk setiap fitur. File gambarnya ada di folder `img/sequence/`.

### Login dengan Google dan Pemulihan Data
File: `sequence_login_pemulihan_layanan.png`

Pihak yang terlibat: Pengguna, LayananAkun (aplikasi), Google, LayananAkun (server), LayananSinkronisasi (aplikasi), dan LayananSinkronisasi (server).

1. Pengguna memilih login dengan Google. LayananAkun (aplikasi) meminta login ke Google dan menerima hasilnya.
2. Jika login gagal atau tidak ada internet, pengguna diberi tahu dan dapat mencoba lagi.
3. Jika login berhasil, LayananAkun (aplikasi) meminta verifikasi akun ke LayananAkun (server). Setelah akun terverifikasi, pengguna diberi tahu bahwa login berhasil.
4. Setelah login, pemulihan data berjalan otomatis. LayananSinkronisasi (aplikasi) meminta data akun ke LayananSinkronisasi (server).
5. Jika akun sudah punya data, server mengirim riwayat asupan dan pengaturan, lalu aplikasi menyimpannya di perangkat. Jika akun belum punya data, server memberi tahu bahwa tidak ada data.

### Catat Asupan Karbohidrat (Scan Barcode)
File: `sequence_catat_asupan_barcode_layanan.png`

Pihak yang terlibat: Pengguna, LayananProduk, Open Food Facts, LayananOCR (server), LayananAsupan, dan LayananSinkronisasi (aplikasi).

1. Pengguna memindai barcode melalui LayananProduk.
2. Jika tidak ada internet, pengguna diberi tahu dan dapat mencoba lagi.
3. Jika ada internet, LayananProduk mencari produk di Open Food Facts.
   - Jika produk ditemukan, Open Food Facts mengirim data produk.
   - Jika produk tidak ditemukan atau Open Food Facts gagal, LayananProduk meminta pengguna memotret label gizi. Foto dikirim ke LayananOCR (server), yang mengembalikan hasil bacaan.
4. LayananProduk menampilkan data karbohidrat, lalu pengguna memasukkan jumlah dan mengonfirmasi.
5. LayananProduk meminta LayananAsupan mencatat asupan. LayananAsupan menghitung karbohidrat, menyimpan entri, memperbarui total, lalu menampilkan total harian kepada pengguna.
6. Jika total melebihi batas, pengguna menerima peringatan.
7. LayananAsupan meminta LayananSinkronisasi menyinkronkan data. Proses ini berjalan tanpa ditunggu (lihat bagian Sinkronisasi).

### Catat Asupan Karbohidrat (Cari Menu)
File: `sequence_cari_menu_layanan.png`

Pihak yang terlibat: Pengguna, LayananMenu, LayananAsupan, dan LayananSinkronisasi (aplikasi).

1. Pengguna mencari menu melalui LayananMenu dan menerima daftar hasil. Data menu tersedia di perangkat, sehingga pencarian dapat dilakukan tanpa internet.
2. Pengguna memilih satu menu, lalu LayananMenu menampilkan halaman detail menu.
3. Pengguna memasukkan jumlah dan mengonfirmasi.
4. LayananMenu meminta LayananAsupan mencatat asupan. LayananAsupan menghitung karbohidrat, menyimpan entri, memperbarui total, lalu menampilkan total harian kepada pengguna.
5. Jika total melebihi batas, pengguna menerima peringatan.
6. LayananAsupan meminta LayananSinkronisasi menyinkronkan data. Proses ini berjalan tanpa ditunggu.

### Hapus Entri Histori
File: `sequence_hapus_entri_layanan.png`

Pihak yang terlibat: Pengguna, LayananAsupan, dan LayananSinkronisasi (aplikasi).

1. Pengguna membuka histori dan menerima daftar entri, dengan entri terbaru di bagian atas.
2. Pengguna memilih entri yang ingin dihapus. LayananAsupan meminta konfirmasi, lalu pengguna mengonfirmasi penghapusan.
3. LayananAsupan menghapus entri dan memperbarui total harian, lalu menampilkan total dan status batas yang sudah diperbarui.
4. LayananAsupan meminta LayananSinkronisasi menyinkronkan data. Proses ini berjalan tanpa ditunggu.

### Sinkronisasi (Kirim ke Server)
File: `seq-sinkronisasi-layanan.png`

Pihak yang terlibat: LayananAsupan, LayananSinkronisasi (aplikasi), PenyimpananLokal, LayananAkun (aplikasi), LayananSinkronisasi (server), dan PenyimpananServer.

1. Sinkronisasi dipicu oleh LayananAsupan setelah pengguna mencatat asupan, menghapus entri, atau mengatur batas. Pemanggil tidak menunggu proses ini selesai.
2. LayananSinkronisasi (aplikasi) mengambil entri yang belum tercadangkan (termasuk entri yang dihapus) dan pengaturan dari PenyimpananLokal.
3. Jika tidak ada data yang belum tercadangkan, proses selesai.
4. Jika ada data yang belum tercadangkan tetapi tidak ada internet, sinkronisasi ditunda dan dicoba lagi nanti.
5. Jika ada internet, LayananSinkronisasi memperbarui sesi melalui LayananAkun (aplikasi).
6. Jika ada entri yang belum tercadangkan, entri dikirim ke LayananSinkronisasi (server) dan disimpan di PenyimpananServer. Jika data yang sama sudah ada di server, data yang lebih baru yang dipakai.
7. Jika ada perubahan batas yang belum tercadangkan, pengaturan dikirim ke server dan disimpan di PenyimpananServer.
8. Jika server menerima data, entri dan pengaturan ditandai sudah tercadangkan di PenyimpananLokal. Jika server gagal menerima, sinkronisasi dicoba lagi nanti.

## Component Diagram
File: folder `img/component/`

Component diagram menggambarkan komponen-komponen penyusun aplikasi HaiGulaku, ketergantungan antar-komponen, dan antarmuka (interface) yang digunakan untuk berkomunikasi dengan server dan layanan eksternal.

**Aplikasi (Android)** terdiri dari:
- **LayananProduk**: menggunakan antarmuka *Data produk* dari Open Food Facts dan antarmuka *Pengenalan label* dari LayananOCR di server. Hasilnya diteruskan ke LayananAsupan.
- **LayananMenu**: mengambil data menu dari PenyimpananLokal, lalu meneruskan asupan ke LayananAsupan.
- **LayananAsupan**: menyimpan data ke PenyimpananLokal dan memicu LayananSinkronisasi.
- **LayananSinkronisasi**: mengambil data dari PenyimpananLokal, menggunakan LayananAkun untuk sesi, dan mengirim data melalui antarmuka *Sinkronisasi data* ke server.
- **LayananAkun**: menggunakan antarmuka *Login Google* dari Google dan antarmuka *Verifikasi akun* dari LayananAkun di server.
- **PenyimpananLokal**: penyimpanan data di perangkat.

**Server** terdiri dari:
- **LayananOCR**: menyediakan antarmuka *Pengenalan label*.
- **LayananSinkronisasi**: menyediakan antarmuka *Sinkronisasi data*.
- **LayananAkun**: menyediakan antarmuka *Verifikasi akun*.
- **PenyimpananServer**: penyimpanan data di server, digunakan oleh LayananAkun dan LayananSinkronisasi.

**Layanan eksternal:**
- **Open Food Facts**: menyediakan antarmuka *Data produk*.
- **Google**: menyediakan antarmuka *Login Google*.

## Deployment Diagram
File: folder `img/deployment/`

Deployment diagram menggambarkan tempat setiap komponen dijalankan. Sistem terdiri dari empat node:

1. **Perangkat Android**: menjalankan LayananProduk, LayananMenu, LayananAsupan, LayananAkun, LayananSinkronisasi, dan PenyimpananLokal.
2. **Server**: menjalankan LayananOCR, LayananAkun, LayananSinkronisasi, dan PenyimpananServer.
3. **Layanan eksternal Open Food Facts**: menyediakan data produk.
4. **Layanan eksternal Google**: menyediakan layanan login.

Hubungan antar-node:
- Perangkat Android ↔ Server: untuk pengenalan label, verifikasi akun, dan sinkronisasi data.
- Perangkat Android ↔ Open Food Facts: untuk mengambil data produk.
- Perangkat Android ↔ Google: untuk login.
