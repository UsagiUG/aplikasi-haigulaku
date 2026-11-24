Berkas ini berisi tiga bagian: `todo`, `software requirements`, dan `decisions`.

- `todo`: yang perlu dikerjakan
- `software requirements`: kebutuhan dan perilaku. 
- `decisions`: keputusan beserta alasan dan opsi yang ditolak. Hanya ditambah, tidak ditimpa.

# todo

- [ ] Membuat diagram konsisten hingga detail terkecil (K-17)
  - [ ] Audit lengkap semua diagram: use case, activity, sequence, class, component, deployment
  - [ ] Samakan pesan di semua sequence dengan nama operasi di class (K-18), dan pastikan setiap operasi yang dipanggil ada di class
  - [ ] Putuskan K-13 (apakah server memanggil Google), lalu selaraskan component, deployment, dan class
  - [ ] Putuskan K-08 (komponen gerbang API di server)
  - [ ] Hapus class diagram versi gabungan ("mengikuti software requirements"), sisakan versi dua kelas per layanan (K-02)
  - Ketidakcocokan yang sudah diketahui:
    - [ ] Component memuat LayananProduk dan LayananMenu ke LayananAsupan, serta LayananOCR dan LayananSinkronisasi (server) ke LayananAkun (server); class belum
    - [ ] Operasi tandaiTercadangkan dipakai di sequence Sinkronisasi tetapi belum ada di PenyimpananLokal
    - [ ] catatAsupan di class menerima jumlah karbohidrat jadi, sedangkan sequence menghitung di LayananAsupan; hitungKarbohidrat belum jelas pemanggilnya
    - [ ] Sequence barcode tidak menunjukkan pemeriksaan sesi sebelum OCR, padahal class dan component menghubungkan LayananProduk ke LayananAkun
    - [ ] Activity Scan Barcode menolak produk tanpa data karbohidrat, sequence hanya menyebut "tidak ada / OFF gagal"
    - [ ] Activity memakai "porsi" dan "porsi atau gram" secara tidak seragam (bagian 8 software requirements: cara menentukan jumlah belum ditetapkan)
    - [ ] Activity Histori dan Hapus belum punya cabang pembatalan (bagian 4 software requirements menyebutnya eksplisit)
    - [ ] Sequence Login: pemicu pemulihan digambar dari luar diagram karena LayananAkun tidak bergantung pada LayananSinkronisasi; periksa terhadap class dan component
    - [ ] Sequence Sinkronisasi tidak memanggil LayananAkun (server) untuk memeriksa akses, padahal component menghubungkannya
  - [ ] Setelah perubahan, samakan deskripsi diagram dengan diagram terbaru
- [ ] Sisipkan gambar diagram ke laporan
- [x] Sequence barcode, cari menu, login dan pemulihan, hapus entri, dan sinkronisasi memakai perantara sinkronisasi (K-04)
- [x] Component dan deployment dibuat

# software requirements

Dokumen ini hanya memuat **kebutuhan dan perilaku** (apa yang terjadi dan siapa yang bertanggung jawab). Cara membuatnya (teknologi, struktur data, protokol, pola kode) **tidak ditentukan di sini** dan diserahkan kepada pelaksana implementasi.

Aturan menulis untuk semua diagram: gambarlah yang terlihat oleh pengguna dan pembagian tanggung jawab antar bagian sistem. Jangan gambar nama tabel, kolom, query, protokol, atau nama kelas teknis.

## 1. Ringkasan
Aplikasi Android untuk mencatat asupan karbohidrat total harian dan memberi peringatan bila melebihi batas. Pengguna dapat melihat histori dan menghapus entri yang salah. Sasaran pengguna termasuk lansia. Pengguna login satu kali dengan akun Google, dan datanya tercadangkan otomatis sehingga dapat dipulihkan di perangkat lain. Nama "HaiGulaku" hanya nama; yang dihitung adalah karbohidrat.

## 2. Keputusan arsitektur
- Platform: Android saja.
- Gaya: client-server dengan **fat client**. Perhitungan, pencarian menu, histori, dan total harian dijalankan di aplikasi, sehingga tetap berfungsi tanpa internet.
- Tiga bagian sistem:
  - **Aplikasi (client):** antarmuka, pencatatan, perhitungan, dan penyimpanan lokal.
  - **Server:** pengenalan label gizi (OCR), akun, dan sinkronisasi data.
  - **Layanan eksternal:** Open Food Facts (OFF) untuk data produk (hanya baca), dan Google untuk login. Mesin OCR (server sendiri atau pihak ke-3) belum ditentukan.
- OFF dipanggil langsung oleh aplikasi. OCR selalu lewat server dan tidak berjalan di perangkat. Fitur OCR dan sinkronisasi hanya dapat dipakai oleh pengguna yang sudah login.

## 3. Data yang dikelola (tingkat konsep)
- **Menu:** nama menu, kandungan karbohidrat, ukuran porsi, dan keterangan (misalnya asal daerah atau komposisi) yang ditampilkan di halaman detail. Tersedia di perangkat, hanya dibaca. Nilainya perkiraan.
- **CatatanAsupan:** tanggal, nama makanan (boleh kosong), jumlah karbohidrat (gram), dan sumber input (barcode, OCR, menu, atau manual).
- **DataGiziSementara:** nama produk (bila tersedia), kandungan karbohidrat, dan ukuran porsi yang diterima dari OFF atau hasil OCR. Bersifat sementara: ditampilkan untuk dikonfirmasi pengguna dan tidak disimpan.
- **Pengaturan batas harian:** jenis batas (standar atau kustom) dan nilainya.
- **Akun:** identitas pengguna dari Google.
- Server menyimpan akun, riwayat asupan, dan pengaturan setiap pengguna. Menu tidak disimpan di server.
- DataGiziSementara tidak disimpan sebagai data produk tersendiri. Nilainya disalin ke CatatanAsupan.
- Total harian tidak disimpan, dihitung dari entri asupan pada tanggal itu.

## 4. Fitur dan perilaku

### Login
- Login wajib, hanya satu kali saat pertama kali memakai aplikasi (instal ulang atau pindah HP dihitung pertama kali).
- Pengguna tidak diminta login ulang selama sesinya masih berlaku. Layar login muncul lagi hanya bila sesi tidak dapat dipertahankan.
- Login membutuhkan internet. Bila gagal atau tidak ada internet, pengguna diberi tahu dan dapat mencoba lagi.
- Bila akun sudah punya data di server, data dipulihkan otomatis setelah login.

### Sinkronisasi
- Setiap entri baru, penghapusan, dan perubahan batas dicadangkan ke server otomatis saat ada internet.
- Saat offline, pencatatan tetap berjalan dan dikirim kemudian saat online.
- Kegagalan sinkronisasi tidak mengganggu pengguna dan dicoba lagi otomatis.
- Entri yang sudah dihapus tidak boleh muncul kembali di perangkat mana pun, termasuk setelah pemulihan.
- Bila data berbeda antar perangkat, data yang paling baru dipakai.

### Metode input
1. **Scan barcode:** aplikasi mencari produk di OFF. Bila produk tidak ditemukan atau OFF gagal, lanjut ke **scan label gizi (OCR)**.
2. **Cari menu:** pengguna mencari di menu lokal (tersedia offline) dan melihat daftar hasil. Pengguna memilih satu menu dari daftar hasil, lalu sistem menampilkan **halaman detail menu**; dari halaman detail pengguna menentukan jumlah yang dikonsumsi dan mengonfirmasi. Halaman detail diperlukan karena nama saja tidak cukup membedakan makanan (misalnya makanan dari daerah berbeda dengan nama sama tetapi komposisi berbeda).
3. **Input manual:** pengguna memasukkan jumlah karbohidrat langsung, dipilih dari menu utama.

### Jalur gagal
- Tidak ada internet saat scan barcode atau OCR: pengguna diberi tahu dan dapat mencoba lagi tanpa kembali ke menu utama.
- OFF tidak merespons atau barcode tidak ditemukan: lanjut ke OCR.
- OCR gagal membaca: pengguna diberi tahu dan dapat mengulang.
- Loop scan boleh berulang.
- Input manual dipilih pengguna sendiri dari menu utama, tidak dipaksa oleh jumlah kegagalan.

### Konfirmasi dan pencatatan
- Pada scan barcode dan cari menu, pengguna menentukan jumlah yang dikonsumsi lalu mengonfirmasi.
- Pada baca label gizi (OCR), hasil pembacaan ditampilkan, pengguna menentukan jumlah, lalu mengonfirmasi hasil pembacaan dan jumlah itu sekaligus (satu konfirmasi). Bila ditolak, pembacaan diulang.
- Setelah dikonfirmasi, karbohidrat dihitung, entri tersimpan, total harian diperbarui, dan data disinkronkan.
- Bila total melebihi batas, pengguna diberi peringatan.

### Histori dan hapus entri
- Dashboard (total karbohidrat hari ini dan status batas) adalah isi halaman utama. Histori (daftar entri) adalah tampilan terpisah.
- Histori menampilkan tanggal, nama makanan, jumlah karbohidrat, dan sumber input; entri terbaru di atas; dapat dibuka untuk semua hari.
- Penghapusan bersifat opsional dan dimulai dari satu entri. Pengguna diminta konfirmasi sebelum entri dihapus (penting bagi lansia). Bila dibatalkan, entri tetap ada.
- Setelah dihapus, total harian dan dashboard diperbarui, dan peringatan hilang bila total kembali di bawah batas.
- Edit entri tidak termasuk cakupan. Koreksi dilakukan dengan hapus lalu input ulang.

### Batas harian
- Pengguna memilih batas standar atau kustom (angka lebih dari 0). Tidak ada satu angka baku untuk karbohidrat, jadi nilai standar ditentukan dari sumber resmi saat penulisan laporan.
- Pengaturan batas ikut tercadangkan.

## 5. Use case (draft)
- Aktor: User. Aktor sekunder: Google (untuk login).
- Use case: Login dengan Google, Pulihkan Data, Sinkronkan Data, Atur Batas Asupan Harian, Catat Asupan Karbohidrat (induk), Scan Barcode Produk, Scan Label Gizi (OCR), Cari Menu, Input Karbohidrat Manual, Lihat Dashboard Total Harian, Lihat Peringatan Batas, Lihat Histori Asupan, Hapus Entri Histori.
- Relasi:
  - Scan Barcode, Cari Menu, Input Manual `--|>` Catat Asupan. User terhubung ke masing-masing metode.
  - Scan Label Gizi `<<extend>>` Scan Barcode (barcode tidak ditemukan atau OFF gagal).
  - Lihat Peringatan Batas `<<extend>>` Catat Asupan (melebihi batas).
  - Hapus Entri Histori `<<extend>>` Lihat Histori Asupan (pengguna memilih menghapus).
  - Pulihkan Data `<<extend>>` Login dengan Google (akun sudah punya data).
  - Login tidak digambar sebagai `<<include>>` dari fitur lain.
  - Sinkronkan Data berjalan otomatis, ditulis sebagai catatan.

## 6. Diagram yang akan dibuat dan tingkat detailnya
Urutan: use case, activity, component, deployment, class, sequence.

| Diagram | Isi yang digambar | Yang tidak digambar |
|---|---|---|
| Use case | Fitur dan relasinya | Alur langkah |
| Activity (utama, Login, Scan, OCR, Cari Menu, Histori dan Hapus, Sinkronisasi) | Keputusan, loop, dan jalur gagal yang terlihat pengguna | Pesan teks persis, nama kolom, mekanisme sesi |
| Component | Modul utama dan antarmukanya di aplikasi dan server | Repository, controller, nama kelas teknis |
| Deployment | Perangkat, server, layanan eksternal, komponen yang ditempatkan pada perangkat atau server, dan komunikasi antarnya | Nama file, driver, protokol rinci |
| Class | Kelas domain (CatatanAsupan, Menu, Pengaturan, Akun, DataGiziSementara), kelas layanan (LayananProduk, LayananMenu, LayananAsupan, LayananAkun, LayananSinkronisasi, LayananOCR), kelas penyimpanan (PenyimpananLokal, PenyimpananServer), kelas eksternal (Open Food Facts, Google), beserta operasi, atribut, dan relasinya | Nama teknologi implementasi (produk database, protokol, mekanisme sesi) |
| Sequence | Urutan interaksi antar bagian sistem | Query, nama endpoint, protokol |

Aturan penggambaran activity: langkah pilihan pengguna (memilih menu, memilih entri untuk dihapus) digambar linear tanpa cabang "tidak memilih". Sifat opsionalnya ditunjukkan di use case diagram (extend) dan di bagian 4. Percabangan dan loop dipakai hanya untuk kondisi sistem dan penolakan atau kegagalan yang disebut eksplisit di bagian 4.

## 7. Di luar cakupan
Kontribusi produk ke OFF, pencarian OFF sebagai metode input, OCR hibrida (lokal + server), iOS, menu diunduh dari server, ekspor/impor cadangan manual, edit entri histori, email + password dan lupa password, logout dan ganti akun, hapus akun.

Pekerjaan lanjutan (future work): sinkronisasi dua arah berkelanjutan, yaitu perubahan yang terjadi di perangkat lain diterima dan diterapkan otomatis oleh perangkat ini. Saat ini sinkronisasi hanya mengirim perubahan ke server dan memulihkan data sekali setelah login. Cara perangkat mengetahui adanya perubahan (perangkat memeriksa berkala atau server memberi tahu) belum ditentukan. Dikerjakan hanya bila waktu memungkinkan.

## 8. Belum ditentukan (tidak menghalangi diagram)
- Mesin OCR: server sendiri atau pihak ke-3, teks biasa atau LLM.
- Asal data gizi menu (disiapkan pengembang) dan nilai batas standar.
- Desain antarmuka (bentuk halaman detail menu, cara menutupnya, tata letak, ukuran huruf, dan teks) ditentukan pada tahap desain UI. Diagram hanya menggambarkan alur dan perilaku, bukan bentuk layar.
- Cara pengguna menentukan jumlah yang dikonsumsi (porsi, gram, atau lainnya) diserahkan kepada pelaksana implementasi.
- Bahasa pemrograman dan framework.
- Logout dan ganti akun, hapus akun, serta kebijakan privasi untuk data kesehatan di server.
- Pemakaian aplikasi bila pengguna belum punya akun Google.

# decisions

Status: FINAL = sudah diputuskan. TERBUKA = belum diputuskan.

## K-01 Batas detail diagram
- Status: FINAL
- Keputusan: kelas layanan, operasi, dan atribut boleh digambar. Yang dilarang hanya teknologi implementasi (SQLite menjadi "Penyimpanan", tanpa REST, token, atau endpoint).
- Alasan: yang menentukan benar atau tidaknya adalah perilaku di bagian 4 software requirements, bukan label konseptual.
- Ditolak: membatasi class diagram pada kelas konseptual saja.

## K-02 Class diagram: dua kelas per layanan
- Status: FINAL
- Keputusan: LayananAkun dan LayananSinkronisasi ada di paket Aplikasi dan paket Server (nama sama, dibedakan paket). Versi gabungan (satu kelas) dibuang.
- Alasan: sejalan dengan component diagram dan sequence Sinkronisasi, dan menampilkan panggilan lintas perangkat. Praktik umum.
- Ditolak: satu kelas gabungan (sah menurut UML, tetapi kurang jelas); pembeda nama seperti LayananAkunKlien.

## K-03 Cakupan aturan 1
- Status: DIGANTIKAN oleh K-17
- Keputusan lama: yang diperiksa hanya keberadaan kelas.
- Alasan diganti: tugas lanjutan mengarah ke implementasi, jadi konsistensi harus sampai detail terkecil.

## K-04 Pencadangan lewat perantara di aplikasi
- Status: FINAL
- Keputusan: LayananAsupan hanya menyimpan lokal lalu memicu LayananSinkronisasi (aplikasi) tanpa menunggu (pesan asinkron). Antrean, offline, dan coba ulang menjadi tanggung jawab modul sinkronisasi.
- Alasan: pencatatan tidak boleh gagal karena jaringan, dan logika offline dan retry berada di satu tempat (bagian 4 software requirements).
- Ditolak: LayananAsupan memanggil server langsung.

## K-05 Akun dan sinkronisasi di aplikasi dipecah
- Status: FINAL
- Keputusan: LayananAkun (login dan sesi) dan LayananSinkronisasi (kirim dan pulihkan) adalah dua kelas terpisah di aplikasi.
- Alasan: LayananProduk perlu sesi pengguna untuk OCR (OCR hanya untuk pengguna yang login).
- Ditolak: satu modul gabungan akun dan sinkronisasi.

## K-06 Sinkronisasi hanya arah kirim
- Status: FINAL
- Keputusan: sequence Sinkronisasi hanya arah kirim. Pemulihan data setelah login digambar di sequence Login. Sinkronisasi dua arah berkelanjutan adalah future work (bagian 7 software requirements).
- Alasan: tenggat laporan, dan software requirements belum menentukan mekanisme pemicunya.

## K-07 Antarmuka component diagram
- Status: FINAL
- Keputusan: antarmuka (lollipop) hanya di batas antar perangkat. Di dalam aplikasi dan di dalam server, komponen bergantung langsung.
- Ditolak: antarmuka pada setiap hubungan antar modul.

## K-08 Komponen gerbang API di server
- Status: TERBUKA
- Keputusan sementara: tidak digambar (controller dan repository tidak digambar menurut bagian 6 software requirements).
- Alternatif: satu komponen "Gerbang API" sebagai titik masuk. Bila dipilih, bagian 6 software requirements dan deployment ikut diubah.

## K-09 Arah panah dependensi
- Status: FINAL
- Keputusan: `client ..> supplier`. Contoh: CatatanAsupan ..> Menu dan CatatanAsupan ..> DataGiziSementara dengan label "nilai disalin dari".
- Alasan: aturan UML. Panah menunjukkan arah ketergantungan, bukan arah aliran data.

## K-10 Hal yang dipertahankan di class diagram
- Status: FINAL
- Keputusan: operasi perbaruiSesi() dipertahankan (bagian 4: pengguna tidak login ulang selama sesi berlaku). Penanda sinkronisasi (diubahPada, dihapusPada, tersinkron) dipertahankan karena bukan teknologi implementasi.

## K-11 Penamaan dan atribut data
- Status: FINAL
- Keputusan: Asupan menjadi CatatanAsupan. Kelas DataGiziSementara ditambahkan (nama produk bila tersedia, kandungan karbohidrat, ukuran porsi; tidak disimpan). Menu: atribut "sumber data" dihapus dan "keterangan pembeda" menjadi "keterangan".
- Alasan: "sumber data" bermakna ganda (atribut menu vs asal data oleh pengembang). Nama deskriptif lebih jelas.
- Catatan: apakah nama makanan kosong atau "unknown" saat nilai disalin adalah keputusan implementasi, tidak ditentukan.

## K-12 Gaya sequence diagram
- Status: FINAL
- Keputusan: level layanan, tanpa antarmuka pengguna. Partisipan memakai nama kelas, dengan "(aplikasi)" atau "(server)" untuk nama ganda. Pesan berupa kata kerja, bukan nama metode atau endpoint. Cabang hanya untuk kondisi yang mengubah partisipan atau urutan, sehingga pembatalan hapus tidak digambar di sequence.
- Catatan: butir "pesan berupa kata kerja, bukan nama metode atau endpoint" DIGANTIKAN oleh K-18. Butir lain tetap berlaku.

## K-13 Server dan Google
- Status: TERBUKA
- Masalah: slide dan K-16 menyatakan token Google diverifikasi server. Component dan deployment tidak menggambar komunikasi server ke Google, dan deskripsi deployment menulis "Server tidak berkomunikasi dengan Google". Class diagram menggambar LayananAkun (server) ke Google.
- Opsi 1: server memverifikasi lewat Google. Tambahkan garis di deployment dan antarmuka di component.
- Opsi 2: server memverifikasi tanpa memanggil Google. Hapus hubungan itu dari class diagram.

## K-14 Daftar dan urutan diagram
- Status: FINAL
- Keputusan: diagram yang dibuat: use case, activity, sequence, class, component, deployment. ERD tidak dibuat.
- Catatan: use case diagram dianggap memenuhi syarat FR.

## K-15 Deployment
- Status: FINAL
- Keputusan: node Perangkat Android (6 komponen aplikasi) dan Server (4 komponen server). Open Food Facts dan Google sebagai node eksternal. Komunikasi digambar antar node tanpa protokol. Mesin OCR tidak digambar (belum ditentukan).

## K-16 Gaya arsitektur
- Status: FINAL
- Keputusan: client-server, secara spesifik fat client.
- Alasan: pencatatan tetap berjalan tanpa internet; OCR di server karena tidak semua perangkat cukup kuat; login diverifikasi di server karena sisi aplikasi tidak dapat dipercaya; salinan di server memungkinkan pemulihan saat ganti perangkat; kunci API pihak ketiga (bila ada, future work) disimpan di server.

## K-17 Konsistensi hingga detail terkecil
- Status: FINAL
- Keputusan: semua diagram konsisten satu sama lain hingga detail terkecil (nama, atribut, operasi, hubungan, kondisi, penempatan).
- Alasan: pekerjaan lanjutan mengarah ke implementasi, sehingga diagram menjadi dasar kode.
- Ditolak: K-03 (hanya keberadaan kelas).
- Konsekuensi: pesan di sequence berpadanan dengan operasi di class penerima, termasuk namanya (diputuskan di K-18).

## K-18 Pesan sequence memakai nama operasi class
- Status: FINAL
- Keputusan: setiap pesan antar kelas di sequence memakai nama operasi publik di kelas penerima.
- Aturan turunan:
  - Sequence hanya menampilkan operasi yang dipanggil lintas kelas. Langkah internal ditulis sebagai pesan ke diri sendiri atau catatan, dan tidak perlu operasi publik sendiri.
  - Pesan dari dan ke Pengguna tetap kata biasa karena Pengguna bukan kelas. Pesan balasan menyatakan hasil, bukan operasi.
  - Pemeriksaan satu arah: setiap pesan di sequence ada sebagai operasi di class. Operasi di class yang tidak muncul di sequence mana pun tidak masalah.
  - Bila sebuah operasi berubah, ubah class dan semua sequence yang memakainya dalam satu perubahan.
- Alasan: konsistensi hingga detail terkecil (K-17).
- Ditolak: pesan berupa kata kerja dengan tabel pemetaan ke operasi (pemeriksaan manual dan mudah tertinggal).
- Parameter: tidak ditampilkan di pesan sequence, hanya nama operasi. Parameter tetap ditulis di class diagram. Perubahan parameter yang hanya mengubah bentuk panggilan tidak mengubah sequence. Bila perubahan itu menambah langkah baru (misalnya data harus diambil dulu dari kelas lain), sequence tetap ditambah satu pesan.

## K-19 Pemulihan data menulis langsung ke penyimpanan lokal
- Status: FINAL
- Keputusan: LayananSinkronisasi (aplikasi) bergantung langsung ke PenyimpananLokal, baik untuk arah kirim maupun pemulihan. Pemulihan data setelah login (entri dan pengaturan batas) ditulis langsung ke PenyimpananLokal, tidak lewat LayananAsupan. Class diagram dan sequence Login mengikuti component diagram.
- Alasan: LayananAsupan sudah memegang pencatatan, total harian, peringatan, histori, dan hapus entri; menambah pemulihan memberinya dua alasan untuk berubah. Pemulihan tidak membutuhkan perhitungan atau peringatan, pengaturan batas bukan urusan LayananAsupan, dan jalur lewat LayananAsupan membuat ketergantungan melingkar dengan K-04. Entri hasil pemulihan harus ditulis apa adanya, termasuk status terhapus (bagian 4 software requirements: entri yang sudah dihapus tidak boleh muncul kembali).
- Ditolak: pemulihan lewat LayananAsupan.
- Catatan: aturan "data paling baru dipakai" dijaga di LayananSinkronisasi. Operasi tulis untuk pemulihan di PenyimpananLokal belum ada di class diagram dan ditambahkan saat class diagram diperbarui.
