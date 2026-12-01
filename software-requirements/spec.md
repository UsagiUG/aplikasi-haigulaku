Berkas ini berisi tiga bagian: `todo`, `software requirements`, dan `decisions`.

- `todo`: yang perlu dikerjakan
- `software requirements`: kebutuhan dan perilaku. 
- `decisions`: berisi keputusan yang sudah diambil dan hal yang belum diputuskan (status TERBUKA). Untuk setiap keputusan, juga dicatat alasannya dan opsi keputusan lain yang ditolak.
  - Perbaikan kecil boleh langsung dilakukan tanpa K baru, asal maknanya tidak berubah. Contohnya membetulkan salah ketik, memperjelas kalimat yang membingungkan, atau menambah penjelasan.
  - Jika isi keputusan berubah, jangan tulis ulang K lama. Tulis K baru yang menyebut dengan tepat bagian K lama yang digantikannya, lalu beri tanda pada bagian K lama itu. Biarkan teks K lama supaya riwayatnya tetap terbaca. Bagian yang tidak diberi tanda masih berlaku.
  - Tanda di K lama ada tiga, dan ditulis di awal butir atau paragraf yang terkena:
    - `[DIGANTIKAN → K-23]`: seluruh bagian ini diganti K-23.
    - `[SEBAGIAN DIGANTIKAN → K-23: "frasa yang diganti"]`: hanya frasa itu yang diganti, sisanya masih berlaku.
    - `[USANG (2026-12-01): alasan]`: bagian ini tidak berlaku lagi dan tidak ada penggantinya, misalnya karena komponennya sudah dihapus.
  - Jangan beri tanda pada Alasan dan Ditolak, karena isinya tetap benar sebagai riwayat.
  - Jangan pecah paragraf K lama menjadi poin, karena maknanya bisa bergeser. Tulis keputusan baru sebagai poin supaya mudah diberi tanda per butir.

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
- [ ] Cek berkala menjadi fitur (K-20). Tidak dikerjakan lagi, digantikan K-25. Urutan kerja:
  - [x] Keputusan dan kontrak ditulis (K-20, bagian 4, 5, 7)
  - [x] Server: 3 perbaikan review (nama makanan boleh kosong, cache kunci Google, tolak diubah_pada lebih dari 5 menit di depan jam server)
  - [ ] Server: cek berkala beserta test (branch spike-sync)
  - [x] Cakupan Android: periksa setelah login dan saat aplikasi dibuka, tanpa WorkManager (K-21)
  - [ ] Diagram diperbarui sekaligus dalam satu perubahan: sequence dan activity Sinkronisasi (pemicu: login dan aplikasi dibuka, tanpa timer), sequence Login (pemulihan memakai mekanisme yang sama), class (operasi baru di K-20), component (tanpa WorkManager), catatan Sinkronkan Data di use case
  - [ ] Aplikasi: gabungkan perubahan dari server tanpa menimpa perubahan yang belum terkirim (aturan gabung di K-20)
- [ ] Koreksi jam HP dengan metode Airship (K-23). Tidak dikerjakan lagi, digantikan K-25.
  - [x] Server: koreksi waktu, cek id entri, tanggal dari zona waktu, beserta test (branch spike-sync)
  - [x] Aplikasi: kirim `dikirim_pada` dan zona waktu, aturan gabung 4 dan 5 tanpa membandingkan jam, tarik ulang dari awal saat `diabaikan` (branch android)
  - [ ] Uji di HP dengan server yang sudah diperbarui
- [ ] OCR dengan bingkai panduan dan saran dari server (K-22)
  - [ ] Diagram: activity OCR dan sequence barcode-OCR menampilkan bingkai panduan dan saran saat karbohidrat tidak terbaca
  - [ ] Server: saran perbaikan foto di hasil OCR, beserta test
- [ ] Server OCR dan server sinkronisasi terpisah (K-24). Tidak dikerjakan lagi, digantikan K-25.
  - [ ] Aplikasi: build gagal bila `haigulaku.syncUrl` kosong, tanpa memakai `haigulaku.serverUrl` sebagai pengganti (branch android)
  - [ ] Server: komentar letak salinan kode login di kedua server, dan test token tidak sah dibalas 401 di kedua server
  - [ ] Server sinkronisasi: `versi` di `GET /health` dan daftar env var di PANDUAN.md (branch spike-sync)
  - [ ] Deploy server sinkronisasi ke Azure, lalu isi `haigulaku.syncUrl`
  - [ ] Deployment diagram: dua node server
- [ ] Sinkronisasi memakai Firebase Firestore (K-25)
  - [ ] Firebase Console: Firebase di project Google Cloud yang sama dengan Client ID login, login Google di Authentication, Firestore di asia-southeast2, aplikasi Android dengan SHA-1, google-services.json, aturan keamanan
  - [x] Putuskan K-26 (pemeriksaan isi data di aturan keamanan): Opsi B
  - [ ] Aplikasi: entri 0 sampai 1000 g boleh dicatat, termasuk produk 0 g dari scan (K-27)
  - [ ] Aplikasi: login ke Firebase dengan token Google, PenyimpananLokal di atas Firestore, hapus Room dan kode sinkronisasi lama beserta test-nya (branch firestore)
  - [ ] Aplikasi: saat layar scan barcode atau scan label gizi dibuka, panggil `GET /health` server OCR tanpa menunggu jawaban, supaya server sudah bangun saat foto dikirim
  - [ ] Uji di HP: catat offline lalu online, lalu login dengan akun yang sama di HP kedua atau emulator (entri baru, hapus entri, batas harian)
  - [ ] Diagram diperbarui sekaligus dalam satu perubahan (daftar di K-25)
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
  - **Server:** pengenalan label gizi (OCR), termasuk pemeriksaan login untuk OCR (K-25).
  - **Layanan eksternal:** Open Food Facts (OFF) untuk data produk (hanya baca), Google untuk akun, dan Firebase untuk login dan penyimpanan cloud data pengguna (K-25). Mesin OCR (server sendiri atau pihak ke-3) belum ditentukan.
- OFF dipanggil langsung oleh aplikasi. OCR selalu lewat server dan tidak berjalan di perangkat. Fitur OCR dan sinkronisasi hanya dapat dipakai oleh pengguna yang sudah login. Sinkronisasi berjalan langsung antara aplikasi dan Firebase, tidak lewat server (K-25).

## 3. Data yang dikelola (tingkat konsep)
- **Menu:** nama menu, kandungan karbohidrat, ukuran porsi, dan keterangan (misalnya asal daerah atau komposisi) yang ditampilkan di halaman detail. Tersedia di perangkat, hanya dibaca. Nilainya perkiraan.
- **CatatanAsupan:** tanggal, nama makanan (boleh kosong), jumlah karbohidrat (gram), dan sumber input (barcode, OCR, menu, atau manual).
- **DataGiziSementara:** nama produk (bila tersedia), kandungan karbohidrat, dan ukuran porsi yang diterima dari OFF atau hasil OCR. Bersifat sementara: ditampilkan untuk dikonfirmasi pengguna dan tidak disimpan.
- **Pengaturan batas harian:** jenis batas (standar atau kustom) dan nilainya.
- **Akun:** identitas pengguna dari Google.
- Firebase menyimpan akun, riwayat asupan, dan pengaturan batas harian setiap pengguna, terpisah per akun. Server tidak menyimpan data pengguna. Menu tidak disimpan di cloud. (K-25)
- DataGiziSementara tidak disimpan sebagai data produk tersendiri. Nilainya disalin ke CatatanAsupan.
- Total harian tidak disimpan, dihitung dari entri asupan pada tanggal itu.

## 4. Fitur dan perilaku

### Login
- Login wajib, hanya satu kali saat pertama kali memakai aplikasi (instal ulang atau pindah HP dihitung pertama kali).
- Pengguna tidak diminta login ulang selama sesinya masih berlaku. Layar login muncul lagi hanya bila sesi tidak dapat dipertahankan.
- Login membutuhkan internet. Bila gagal atau tidak ada internet, pengguna diberi tahu dan dapat mencoba lagi.
- Bila akun sudah punya data di cloud, data dipulihkan otomatis setelah login.

### Sinkronisasi
- Setiap entri baru, penghapusan, dan perubahan batas dicadangkan ke cloud otomatis saat ada internet.
- Saat offline, pencatatan tetap berjalan dan dikirim kemudian saat online.
- Kegagalan sinkronisasi tidak mengganggu pengguna dan dicoba lagi otomatis.
- Entri yang sudah dihapus tidak boleh muncul kembali di perangkat mana pun, termasuk setelah pemulihan. Isi entri yang dihapus juga dibuang dari cloud (K-25).
- Entri tidak bisa diubah, sehingga entri dari dua perangkat tidak pernah bentrok. Bila batas harian diubah di dua perangkat, perubahan yang terakhir sampai di cloud dipakai (K-25).
- Perubahan dari perangkat lain (entri baru, penghapusan, dan perubahan batas) diterima otomatis selama aplikasi terbuka dan ada internet (K-25). Pengguna tidak perlu menekan apa pun, dan tidak ada pemberitahuan.
- Perubahan di perangkat ini yang belum terkirim tidak boleh hilang atau tertimpa oleh perubahan yang diterima, kecuali penghapusan: entri yang sudah dihapus di perangkat mana pun tetap terhapus.

### Metode input
1. **Scan barcode:** aplikasi mencari produk di OFF. Bila produk tidak ditemukan atau OFF gagal, lanjut ke **scan label gizi (OCR)**.
2. **Cari menu:** pengguna mencari di menu lokal (tersedia offline) dan melihat daftar hasil. Pengguna memilih satu menu dari daftar hasil, lalu sistem menampilkan **halaman detail menu**; dari halaman detail pengguna menentukan jumlah yang dikonsumsi dan mengonfirmasi. Halaman detail diperlukan karena nama saja tidak cukup membedakan makanan (misalnya makanan dari daerah berbeda dengan nama sama tetapi komposisi berbeda).
3. **Input manual:** pengguna memasukkan jumlah karbohidrat langsung, dipilih dari menu utama.

### Scan label gizi (OCR)
- Layar kamera menampilkan bingkai panduan dan petunjuk "Isi bingkai dengan tabel Informasi Nilai Gizi". Aplikasi tidak memeriksa foto sebelum dikirim (OCR tidak berjalan di perangkat); bingkai hanya petunjuk visual. (K-22)
- OCR dirancang untuk foto tabel yang memenuhi bingkai, lurus, dan terang. Foto di luar kondisi itu boleh gagal dibaca. (K-22)
- Bila karbohidrat tidak terbaca, server menyertakan saran perbaikan foto berdasarkan teks yang terbaca, misalnya tabel terbaca tetapi tulisannya terlalu kecil di foto: "Dekatkan kamera sampai tabel memenuhi bingkai". (K-22)

### Jalur gagal
- Tidak ada internet saat scan barcode atau OCR: pengguna diberi tahu dan dapat mencoba lagi tanpa kembali ke menu utama.
- OFF tidak merespons atau barcode tidak ditemukan: lanjut ke OCR.
- OCR gagal membaca: pengguna diberi tahu, beserta saran dari server bila ada, dan dapat mengulang foto. (K-22)
- Loop scan boleh berulang.
- Input manual dipilih pengguna sendiri dari menu utama, tidak dipaksa oleh jumlah kegagalan.

### Konfirmasi dan pencatatan
- Pada scan barcode dan cari menu, pengguna menentukan jumlah yang dikonsumsi lalu mengonfirmasi.
- Pada baca label gizi (OCR), hasil pembacaan ditampilkan, pengguna menentukan jumlah, lalu mengonfirmasi hasil pembacaan dan jumlah itu sekaligus (satu konfirmasi). Bila ditolak, pembacaan diulang.
- Jumlah karbohidrat satu entri boleh 0 sampai 1000 g. Angka negatif atau lebih dari 1000 g ditolak dengan pesan. Produk 0 g (misalnya air mineral) tetap bisa dicatat. (K-27)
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
  - Sinkronkan Data berjalan otomatis, ditulis sebagai catatan. Catatannya mencakup dua arah: mengirim perubahan ke cloud, dan menerima perubahan dari perangkat lain selama aplikasi terbuka (K-25).
  - Pulihkan Data memakai mekanisme yang sama dengan menerima perubahan: setelah login, data akun di cloud terbaca ke perangkat (K-25).

## 6. Diagram yang akan dibuat dan tingkat detailnya
Urutan: use case, activity, component, deployment, class, sequence.

| Diagram | Isi yang digambar | Yang tidak digambar |
|---|---|---|
| Use case | Fitur dan relasinya | Alur langkah |
| Activity (utama, Login, Scan, OCR, Cari Menu, Histori dan Hapus, Sinkronisasi) | Keputusan, loop, dan jalur gagal yang terlihat pengguna | Pesan teks persis, nama kolom, mekanisme sesi |
| Component | Modul utama dan antarmukanya di aplikasi dan server | Repository, controller, nama kelas teknis |
| Deployment | Perangkat, server, layanan eksternal, komponen yang ditempatkan pada perangkat atau server, dan komunikasi antarnya | Nama file, driver, protokol rinci |
| Class | Kelas domain (CatatanAsupan, Menu, Pengaturan, Akun, DataGiziSementara), kelas layanan (LayananProduk, LayananMenu, LayananAsupan, LayananAkun, LayananOCR), kelas penyimpanan (PenyimpananLokal), kelas eksternal (Open Food Facts, Google, Firebase) (K-25), beserta operasi, atribut, dan relasinya | Nama teknologi implementasi (produk database, protokol, mekanisme sesi) |
| Sequence | Urutan interaksi antar bagian sistem | Query, nama endpoint, protokol |

Aturan penggambaran activity: langkah pilihan pengguna (memilih menu, memilih entri untuk dihapus) digambar linear tanpa cabang "tidak memilih". Sifat opsionalnya ditunjukkan di use case diagram (extend) dan di bagian 4. Percabangan dan loop dipakai hanya untuk kondisi sistem dan penolakan atau kegagalan yang disebut eksplisit di bagian 4.

## 7. Di luar cakupan
Kontribusi produk ke OFF, pencarian OFF sebagai metode input, OCR hibrida (lokal + server), iOS, menu diunduh dari server, ekspor/impor cadangan manual, edit entri histori, email + password dan lupa password, logout dan ganti akun, hapus akun.

Pekerjaan lanjutan (future work): sinkronisasi otomatis saat aplikasi tidak dibuka (*background sync*, memakai WorkManager; Android menjalankannya paling cepat setiap 15 menit dan bisa menundanya lebih lama untuk hemat baterai); server memberi tahu perangkat secara langsung saat ada perubahan (notifikasi dorong), sehingga perubahan muncul seketika. Penerimaan perubahan selama aplikasi terbuka sudah menjadi fitur (K-25).

## 8. Belum ditentukan (tidak menghalangi diagram)
- Mesin OCR: server sendiri atau pihak ke-3, teks biasa atau LLM.
- Asal data gizi menu (disiapkan pengembang) dan nilai batas standar.
- Desain antarmuka (bentuk halaman detail menu, cara menutupnya, tata letak, ukuran huruf, dan teks) ditentukan pada tahap desain UI. Diagram hanya menggambarkan alur dan perilaku, bukan bentuk layar.
- Cara pengguna menentukan jumlah yang dikonsumsi (porsi, gram, atau lainnya) diserahkan kepada pelaksana implementasi.
- Bahasa pemrograman dan framework.
- Logout dan ganti akun, hapus akun, serta kebijakan privasi untuk data kesehatan yang disimpan di Firebase (K-25).
- Pemakaian aplikasi bila pengguna belum punya akun Google.

# decisions

Status:
- FINAL: sudah diputuskan.
- TERBUKA: belum diputuskan.
- SEBAGIAN DIGANTIKAN: sebagian isi diganti K lain. Lihat tanda di butir atau paragrafnya.
- SEBAGIAN USANG: sebagian isi tidak berlaku lagi dan tidak ada penggantinya. Lihat tanda di butir atau paragrafnya.
- DIGANTIKAN oleh K-xx: seluruh isi diganti K-xx.
- USANG: seluruh isi tidak berlaku lagi dan tidak ada penggantinya.

Status boleh campuran, misalnya "SEBAGIAN DIGANTIKAN, SEBAGIAN USANG".

## K-01 Batas detail diagram
- Status: FINAL
- Keputusan: kelas layanan, operasi, dan atribut boleh digambar. Yang dilarang hanya teknologi implementasi (SQLite menjadi "Penyimpanan", tanpa REST, token, atau endpoint).
- Alasan: yang menentukan benar atau tidaknya adalah perilaku di bagian 4 software requirements, bukan label konseptual.
- Ditolak: membatasi class diagram pada kelas konseptual saja.

## K-02 Class diagram: dua kelas per layanan
- Status: SEBAGIAN DIGANTIKAN (2026-12-01)
- [SEBAGIAN DIGANTIKAN → K-25: "dan LayananSinkronisasi"] Keputusan: LayananAkun dan LayananSinkronisasi ada di paket Aplikasi dan paket Server (nama sama, dibedakan paket). Versi gabungan (satu kelas) dibuang.
- Alasan: sejalan dengan component diagram dan sequence Sinkronisasi, dan menampilkan panggilan lintas perangkat. Praktik umum.
- Ditolak: satu kelas gabungan (sah menurut UML, tetapi kurang jelas); pembeda nama seperti LayananAkunKlien.

## K-03 Cakupan aturan 1
- Status: DIGANTIKAN oleh K-17
- Keputusan lama: yang diperiksa hanya keberadaan kelas.
- Alasan diganti: tugas lanjutan mengarah ke implementasi, jadi konsistensi harus sampai detail terkecil.

## K-04 Pencadangan lewat perantara di aplikasi
- Status: SEBAGIAN DIGANTIKAN (2026-12-01)
- [SEBAGIAN DIGANTIKAN → K-25: "lalu memicu LayananSinkronisasi (aplikasi) tanpa menunggu (pesan asinkron). Antrean, offline, dan coba ulang menjadi tanggung jawab modul sinkronisasi."] Keputusan: LayananAsupan hanya menyimpan lokal lalu memicu LayananSinkronisasi (aplikasi) tanpa menunggu (pesan asinkron). Antrean, offline, dan coba ulang menjadi tanggung jawab modul sinkronisasi.
- Alasan: pencatatan tidak boleh gagal karena jaringan, dan logika offline dan retry berada di satu tempat (bagian 4 software requirements).
- Ditolak: LayananAsupan memanggil server langsung.

## K-05 Akun dan sinkronisasi di aplikasi dipecah
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- Keputusan: LayananAkun (login dan sesi) dan LayananSinkronisasi (kirim dan pulihkan) adalah dua kelas terpisah di aplikasi.
- Alasan: LayananProduk perlu sesi pengguna untuk OCR (OCR hanya untuk pengguna yang login).
- Ditolak: satu modul gabungan akun dan sinkronisasi.

## K-06 Sinkronisasi hanya arah kirim
- Status: DIGANTIKAN oleh K-20 (2026-11-28)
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
- Status: SEBAGIAN DIGANTIKAN (2026-12-01)
- [SEBAGIAN DIGANTIKAN → K-25: "Penanda sinkronisasi (diubahPada, dihapusPada, tersinkron) dipertahankan karena bukan teknologi implementasi."] Keputusan: operasi perbaruiSesi() dipertahankan (bagian 4: pengguna tidak login ulang selama sesi berlaku). Penanda sinkronisasi (diubahPada, dihapusPada, tersinkron) dipertahankan karena bukan teknologi implementasi.

## K-11 Penamaan dan atribut data
- Status: FINAL
- Keputusan: Asupan menjadi CatatanAsupan. Kelas DataGiziSementara ditambahkan (nama produk bila tersedia, kandungan karbohidrat, ukuran porsi; tidak disimpan). Menu: atribut "sumber data" dihapus dan "keterangan pembeda" menjadi "keterangan".
- Alasan: "sumber data" bermakna ganda (atribut menu vs asal data oleh pengembang). Nama deskriptif lebih jelas.
- Catatan: apakah nama makanan kosong atau "unknown" saat nilai disalin adalah keputusan implementasi, tidak ditentukan.

## K-12 Gaya sequence diagram
- Status: SEBAGIAN DIGANTIKAN
- [SEBAGIAN DIGANTIKAN → K-18: "Pesan berupa kata kerja, bukan nama metode atau endpoint."] Keputusan: level layanan, tanpa antarmuka pengguna. Partisipan memakai nama kelas, dengan "(aplikasi)" atau "(server)" untuk nama ganda. Pesan berupa kata kerja, bukan nama metode atau endpoint. Cabang hanya untuk kondisi yang mengubah partisipan atau urutan, sehingga pembatalan hapus tidak digambar di sequence.

## K-13 Server dan Google
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- Masalah: slide dan K-16 menyatakan token Google diverifikasi server. Component dan deployment tidak menggambar komunikasi server ke Google, dan deskripsi deployment menulis "Server tidak berkomunikasi dengan Google". Class diagram menggambar LayananAkun (server) ke Google.
- Opsi 1: server memverifikasi lewat Google. Tambahkan garis di deployment dan antarmuka di component.
- Opsi 2: server memverifikasi tanpa memanggil Google. Hapus hubungan itu dari class diagram.

## K-14 Daftar dan urutan diagram
- Status: FINAL
- Keputusan: diagram yang dibuat: use case, activity, sequence, class, component, deployment. ERD tidak dibuat.
- Catatan: use case diagram dianggap memenuhi syarat FR.

## K-15 Deployment
- Status: SEBAGIAN DIGANTIKAN (2026-12-01)
- [SEBAGIAN DIGANTIKAN → K-24: "dan Server (4 komponen server)"] [SEBAGIAN DIGANTIKAN → K-25: "(6 komponen aplikasi)"] Keputusan: node Perangkat Android (6 komponen aplikasi) dan Server (4 komponen server). Open Food Facts dan Google sebagai node eksternal. Komunikasi digambar antar node tanpa protokol. Mesin OCR tidak digambar (belum ditentukan).

## K-16 Gaya arsitektur
- Status: FINAL
- Keputusan: client-server, secara spesifik fat client.
- Alasan: pencatatan tetap berjalan tanpa internet; OCR di server karena tidak semua perangkat cukup kuat; login diverifikasi di server karena sisi aplikasi tidak dapat dipercaya; salinan di server memungkinkan pemulihan saat ganti perangkat; kunci API pihak ketiga (bila ada, future work) disimpan di server.

## K-17 Konsistensi hingga detail terkecil
- Status: FINAL
- Keputusan: semua diagram konsisten satu sama lain hingga detail terkecil (nama, atribut, operasi, hubungan, kondisi, penempatan).
- Menggantikan K-03.
- Alasan: pekerjaan lanjutan mengarah ke implementasi, sehingga diagram menjadi dasar kode.
- Ditolak: K-03 (hanya keberadaan kelas).
- Konsekuensi: pesan di sequence berpadanan dengan operasi di class penerima, termasuk namanya (diputuskan di K-18).

## K-18 Pesan sequence memakai nama operasi class
- Status: FINAL
- Keputusan: setiap pesan antar kelas di sequence memakai nama operasi publik di kelas penerima.
- Menggantikan bagian K-12: "Pesan berupa kata kerja, bukan nama metode atau endpoint."
- Aturan turunan:
  - Sequence hanya menampilkan operasi yang dipanggil lintas kelas. Langkah internal ditulis sebagai pesan ke diri sendiri atau catatan, dan tidak perlu operasi publik sendiri.
  - Pesan dari dan ke Pengguna tetap kata biasa karena Pengguna bukan kelas. Pesan balasan menyatakan hasil, bukan operasi.
  - Pemeriksaan satu arah: setiap pesan di sequence ada sebagai operasi di class. Operasi di class yang tidak muncul di sequence mana pun tidak masalah.
  - Bila sebuah operasi berubah, ubah class dan semua sequence yang memakainya dalam satu perubahan.
- Alasan: konsistensi hingga detail terkecil (K-17).
- Ditolak: pesan berupa kata kerja dengan tabel pemetaan ke operasi (pemeriksaan manual dan mudah tertinggal).
- Parameter: tidak ditampilkan di pesan sequence, hanya nama operasi. Parameter tetap ditulis di class diagram. Perubahan parameter yang hanya mengubah bentuk panggilan tidak mengubah sequence. Bila perubahan itu menambah langkah baru (misalnya data harus diambil dulu dari kelas lain), sequence tetap ditambah satu pesan.

## K-19 Pemulihan data menulis langsung ke penyimpanan lokal
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- Keputusan: LayananSinkronisasi (aplikasi) bergantung langsung ke PenyimpananLokal, baik untuk arah kirim maupun pemulihan. Pemulihan data setelah login (entri dan pengaturan batas) ditulis langsung ke PenyimpananLokal, tidak lewat LayananAsupan. Class diagram dan sequence Login mengikuti component diagram.
- Alasan: LayananAsupan sudah memegang pencatatan, total harian, peringatan, histori, dan hapus entri; menambah pemulihan memberinya dua alasan untuk berubah. Pemulihan tidak membutuhkan perhitungan atau peringatan, pengaturan batas bukan urusan LayananAsupan, dan jalur lewat LayananAsupan membuat ketergantungan melingkar dengan K-04. Entri hasil pemulihan harus ditulis apa adanya, termasuk status terhapus (bagian 4 software requirements: entri yang sudah dihapus tidak boleh muncul kembali).
- Ditolak: pemulihan lewat LayananAsupan.
- Catatan: aturan "data paling baru dipakai" dijaga di LayananSinkronisasi. Operasi tulis untuk pemulihan di PenyimpananLokal belum ada di class diagram dan ditambahkan saat class diagram diperbarui.

## K-20 Cek berkala: menerima perubahan dari perangkat lain
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- [SEBAGIAN DIGANTIKAN → K-21: "dan berkala saat ada internet"] Keputusan: sinkronisasi menjadi dua arah. Selain mengirim, aplikasi menarik perubahan dari server: setelah login (dari awal, inilah Pulihkan Data), setiap kali aplikasi dibuka, dan berkala saat ada internet. Menggantikan K-06. Notifikasi dorong dari server tetap future work (bagian 7).
- Alasan: data di dua perangkat bisa berbeda sampai instal ulang, dan entri yang dihapus di HP lain tetap tampil di HP ini (temuan review spike-sync). Mekanisme tarik cukup murah karena server dan login sudah jalan.
- Ditolak: notifikasi dorong (butuh layanan tambahan dan waktu); memulihkan semua data setiap aplikasi dibuka (boros dan lambat bila data banyak); penanda berdasarkan jam HP (jam HP bisa salah, entri bisa terlewat).
- Konsekuensi: balasan khusus `terhapus_di_server` tidak diperlukan, karena versi yang menang datang lewat cek berkala. Pemulihan setiap aplikasi dibuka tidak diperlukan. K-19 tetap berlaku: perubahan yang diterima ditulis langsung ke PenyimpananLokal oleh LayananSinkronisasi (aplikasi), tidak lewat LayananAsupan.
- Catatan diagram: diagram menggambar "periksa perubahan" dan "terapkan perubahan", tanpa endpoint, penanda teknis, atau ukuran halaman (K-01). Kontrak di bawah hanya untuk kode.

### Usulan operasi untuk class diagram (final saat class diagram diperbarui)
- LayananSinkronisasi (aplikasi): `periksaPerubahan()`. Mengirim antrean dulu, lalu menarik perubahan, lalu menerapkannya.
- LayananSinkronisasi (server): `ambilPerubahan(akun, penanda)`.
- PenyimpananServer: `bacaPerubahanSejak(akun, penanda, batas)`.
- PenyimpananLokal: `terapkanPerubahan(daftarPerubahan)`, `bacaPenanda()`, `simpanPenanda(penanda)`. `terapkanPerubahan` juga menggantikan operasi tulis untuk pemulihan yang disebut di catatan K-19.

### Kontrak teknis (untuk kode server dan aplikasi)
Endpoint: `GET /sync/perubahan?sejak=<penanda>&batas=<n>`, wajib login seperti endpoint sinkronisasi lain (`Authorization: Bearer <ID token Google>`, akun = `sub`, token tidak sah 401). Hanya data milik akun itu.

Penanda (nomor urut dari server, bukan jam):
- Server menyimpan satu nomor urut per akun. Setiap kali entri atau pengaturan akun itu berubah di server (baru, ditimpa, atau dihapus), nomor urut akun dinaikkan 1 dan baris itu diberi nomor tersebut. Kenaikan nomor dan penulisan baris terjadi dalam satu transaksi, dengan baris akun dikunci, supaya nomor tidak pernah tertukar urutan atau terlewat dibaca. Permintaan yang diabaikan (versi lebih lama) tidak menaikkan nomor.
- Aplikasi memperlakukan penanda sebagai teks apa adanya: menyimpan dan mengirim balik, tidak menghitung atau membandingkannya.
- `sejak` kosong atau `0` berarti dari awal (pemulihan setelah login).
- `sejak` bukan bilangan bulat ≥ 0: 422. `sejak` lebih besar dari nomor urut akun saat ini (misalnya database server pernah diganti): 409 dengan `{"kode": "penanda_tidak_dikenal"}`, lalu aplikasi menghapus penandanya dan menarik ulang dari awal.

Pembagian halaman:
- Baris diurutkan menurut nomor urut naik. `batas` bawaan 200, maksimal 500 (lebih dari itu: 422).
- Balasan:
```json
{
  "entri": [
    {"id": "uuid", "tanggal": "2026-11-28", "nama_makanan": "Nasi goreng", "karbohidrat_g": 54.5,
     "sumber": "menu", "diubah_pada": "2026-11-28T07:00:00Z", "dihapus_pada": null},
    {"id": "uuid-lain", "tanggal": null, "nama_makanan": null, "karbohidrat_g": null,
     "sumber": null, "diubah_pada": "2026-11-28T08:00:00Z", "dihapus_pada": "2026-11-28T08:00:00Z"}
  ],
  "pengaturan": {"jenis_batas": "kustom", "nilai_batas_g": 130, "diubah_pada": "2026-11-28T07:00:00Z"},
  "penanda": "57",
  "masih_ada": false
}
```
- Entri terhapus ikut dikirim (hanya `id`, `diubah_pada`, `dihapus_pada`; isinya sudah dibuang server, sesuai HASIL.md spike-sync).
- `pengaturan` berisi `null` bila tidak berubah sejak penanda. Pengaturan ikut dihitung dalam `batas` halaman.
- `penanda` adalah nomor urut baris terakhir di halaman itu, atau sama dengan `sejak` bila tidak ada perubahan.
- `masih_ada: true` berarti aplikasi langsung meminta halaman berikutnya dengan penanda baru, sampai `false`. Aplikasi menyimpan penanda setelah setiap halaman selesai diterapkan, sehingga bila terputus di tengah, pemeriksaan berikutnya melanjutkan dari situ.
- `GET /sync/pulihkan` boleh dihapus: pemulihan sama dengan `sejak=0` sampai `masih_ada: false`.

Kapan aplikasi memeriksa:
- [SEBAGIAN DIGANTIKAN → K-21: "dan tugas berkala Android (WorkManager)" serta kalimat tentang selang tugas berkala] Setelah login (dari awal), setiap aplikasi dibuka atau kembali ke depan, dan tugas berkala Android (WorkManager) dengan syarat ada internet. Selang tugas berkala minimal 15 menit (batas bawah Android); Android bisa menundanya lebih lama untuk hemat baterai.
- Setiap pemeriksaan: kirim antrean yang belum terkirim dulu, baru tarik perubahan. Kegagalan tidak ditampilkan ke pengguna dan dicoba lagi pada pemeriksaan berikutnya (bagian 4).
- Hanya satu pemeriksaan berjalan pada satu waktu; pemicu yang datang saat pemeriksaan berjalan diabaikan.

Aturan gabung di aplikasi (per entri, berdasarkan `id`):
1. Entri dari server terhapus: hapus juga di HP (tandai terhapus), apa pun keadaan lokalnya. Penghapusan final.
2. Entri lokal sudah terhapus: tetap terhapus, entri dari server diabaikan.
3. Entri belum ada di HP: simpan apa adanya, tandai sudah tersinkron.
4. [DIGANTIKAN → K-23] Entri lokal punya perubahan yang belum terkirim: pertahankan versi lokal bila `diubah_pada` lokal lebih baru; versi lokal akan dikirim dan server memutuskan. Selain itu pakai versi server.
5. [DIGANTIKAN → K-23] Selain itu: pakai versi server bila `diubah_pada`-nya lebih baru, dan tandai tersinkron.
- Pengaturan: aturan 4 dan 5 yang sama.
- [SEBAGIAN DIGANTIKAN → K-23: "aturan di atas membuatnya tidak mengubah apa-apa"] Perubahan milik HP ini sendiri juga kembali lewat cek berkala; aturan di atas membuatnya tidak mengubah apa-apa.
- Setelah perubahan diterapkan, total harian, dashboard, dan peringatan dihitung ulang dari penyimpanan lokal.

Test minimal di server: halaman pertama dari 0, pembagian halaman dengan `masih_ada`, penanda tidak berubah bila tidak ada perubahan, entri terhapus ikut tanpa isi, pengaturan hanya muncul bila berubah, versi lama yang diabaikan tidak menaikkan nomor urut, akun A tidak melihat perubahan akun B, `sejak` terlalu besar 409, `sejak` dan `batas` tidak sah 422, token tidak sah 401.

## K-21 Cakupan cek berkala di Android: tanpa sinkronisasi otomatis saat aplikasi tidak dibuka
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- Keputusan: aplikasi memeriksa perubahan hanya setelah login (dari awal) dan setiap kali aplikasi dibuka atau kembali ke depan, bila ada internet. Sinkronisasi otomatis saat aplikasi tidak dibuka (*background sync*, WorkManager) tidak dibuat untuk tenggat ini dan menjadi future work (bagian 7). Menggantikan pemicu berkala di K-20; kontrak server, penanda, pembagian halaman, dan aturan gabung K-20 tetap berlaku.
- Alasan: aplikasi tidak punya pemberitahuan, jadi pengguna hanya melihat data saat aplikasi terbuka, dan saat itu pemeriksaan sudah berjalan. WorkManager menambah sekitar setengah hari kerja Android, dan waktu jalannya di HP tidak bisa dijamin (paling cepat setiap 15 menit, Android bisa menundanya lebih lama untuk hemat baterai).
- Ditolak: WorkManager sekarang (Opsi A); manfaatnya kecil dibanding risiko jadwal.
- Konsekuensi: nama "cek berkala" tetap dipakai untuk mekanisme ini. Activity Sinkronisasi tidak punya awal dari timer, component tanpa WorkManager. Worker bisa ditambahkan nanti dengan memanggil `periksaPerubahan()` yang sama, tanpa mengubah server.

## K-22 OCR: bingkai panduan dan saran dari server
- Status: FINAL (2026-11-29)
- Keputusan: (1) layar kamera scan label gizi menampilkan bingkai panduan statis dan petunjuk agar tabel Informasi Nilai Gizi memenuhi bingkai; OCR dirancang untuk foto seperti itu. (2) Bila karbohidrat tidak terbaca, server menyertakan saran perbaikan foto (misalnya "dekatkan kamera") yang ditentukan dari posisi dan ukuran teks yang terbaca; aplikasi menampilkannya bersama pesan gagal, dan pengguna dapat mengulang foto.
- Alasan: pada uji spike OCR, kegagalan membaca karbohidrat terjadi pada foto yang tabelnya kecil di dalam foto (angka kecil tidak terbaca oleh OCR), bukan karena parser. Aplikasi tidak dapat menilai foto sebelum dikirim karena OCR tidak berjalan di perangkat (bagian 2), jadi petunjuk diberikan di awal (bingkai) dan sesudah OCR (saran dari server).
- Ditolak: mendeteksi tabel langsung di kamera sebelum memotret (butuh pengenalan teks di perangkat, bertentangan dengan bagian 2); hanya menulis syarat foto tanpa bantuan di aplikasi (pengguna, termasuk lansia, tidak tahu kenapa gagal).

## K-23 Koreksi jam HP dengan metode Airship
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- Keputusan:
  - Aplikasi mengirim `dikirim_pada`, yaitu jam HP saat mengirim, di setiap kiriman entri dan batas harian. Server menghitung waktu terkoreksi = jam server saat menerima − (`dikirim_pada` − `diubah_pada`). Hasilnya tidak boleh melewati jam server. `dihapus_pada` dikoreksi dengan cara yang sama. Server menyimpan dan mengirim waktu terkoreksi, bukan jam HP.
  - Server tidak menolak kiriman karena jam HP. Penolakan waktu yang lebih dari 5 menit di depan jam server dihapus.
  - Entri: server memeriksa `id` dulu, karena entri tidak bisa diubah di aplikasi.
    - `id` belum ada: entri disimpan dengan waktu terkoreksi.
    - `id` sudah ada dan kiriman berupa penghapusan: penghapusan menang.
    - `id` sudah ada dan kiriman bukan penghapusan: kiriman dianggap kiriman ulang. Server membalas `diterima` tanpa membandingkan waktu, dan tidak ada yang berubah.
  - Batas harian: tetap satu baris per akun. Waktu terkoreksi yang paling akhir menang. Tidak ada penanganan khusus untuk kiriman ulang.
  - `tanggal` entri: aplikasi mengirim zona waktu HP saat entri dicatat (`zona_waktu`, misalnya `+07:00`). Bila koreksinya lebih dari 5 menit, server menghitung `tanggal` dari waktu terkoreksi dalam zona itu. Bila tidak, `tanggal` dari HP dipakai, supaya entri yang dicatat menjelang tengah malam tidak pindah hari hanya karena jeda jaringan.
  - Aturan gabung 4 dan 5 di aplikasi tidak membandingkan jam. Perubahan lokal yang belum terkirim selalu dipertahankan, dan server yang memutuskan saat perubahan itu dikirim. Selain itu, versi server selalu dipakai. Berlaku juga untuk pengaturan. Menggantikan aturan gabung 4 dan 5 di K-20.
  - Untuk entri dari server, termasuk entri milik HP ini sendiri, aplikasi memakai `tanggal` dan waktu dibuat dari server. Waktu dibuat diambil dari `diubah_pada` terkoreksi, karena entri tidak bisa diubah.
  - Bila server membalas `diabaikan`, aplikasi menandai data itu terkirim, lalu menarik ulang perubahan dari awal (penanda `0`).
  - Aplikasi tidak menampilkan peringatan jam HP. Data dipakai apa adanya.
- Alasan:
  - Aturan "data paling baru dipakai" di K-20 membandingkan jam HP, padahal jam HP bisa salah. Jam yang maju membuat kiriman ditolak dan tertahan di antrean. Jam yang mundur membuat perubahan batas kalah tanpa terlihat oleh pengguna.
  - Metode Airship memakai selisih waktu kirim dan waktu kejadian yang diukur dengan jam HP yang sama, sehingga salah jam HP saling meniadakan [1]. Di Android, waktu kirim lebih akhir dari waktu kejadian pada 99,998% kasus, dan bila tidak, Airship memakai waktu tiba di server [1]. Jam HP yang salah memang jarang: sekitar 2% HP meleset 3 menit atau lebih, terbagi rata antara terlalu cepat dan terlalu lambat [1].
  - Aturan gabung di aplikasi tidak membandingkan jam, karena jam HP dan waktu terkoreksi server bukan ukuran yang sama.
  - Setelah `diabaikan`, aplikasi menarik dari awal karena versi pemenang di server bisa bernomor urut lebih kecil dari penanda HP. Versi itu tidak akan datang bila penarikan dilanjutkan dari penanda.
  - `tanggal` entri dihitung server karena hanya server yang tahu waktu terkoreksi. Zona waktu dikirim HP karena server tidak tahu zona pengguna.
- Ditolak: urutan tiba di server (perubahan offline yang lama bisa menimpa perubahan yang lebih baru); tetap memakai jam HP dan menolak waktu lebih dari 5 menit di depan jam server (kiriman dari HP berjam maju tertahan, dan perubahan dari HP berjam mundur kalah); memakai `elapsedRealtime` Android untuk menutup kelemahan jam yang dibetulkan di antara kejadian dan pengiriman; peringatan jam HP ke pengguna.
- Konsekuensi dan keterbatasan:
  - Bila jam HP berubah di antara kejadian dan pengiriman, waktu terkoreksi ikut salah sebesar perubahan itu. Contohnya, jam HP ter-reset ke tahun 2000 saat baterai habis, perubahan dibuat offline, lalu jam dibetulkan jaringan sebelum perubahan terkirim. Perubahan itu tercatat di server bertanggal tahun 2000. Entri tetap tersimpan, tetapi perubahan batas bisa kalah. Ini diterima sebagai konsekuensi.
  - Bila jam HP salah sampai bertahun-tahun, koneksi HTTPS gagal karena sertifikat server dianggap tidak berlaku. HP tidak bisa sinkron sampai jamnya dibetulkan, lalu keterbatasan di atas berlaku.
  - Koreksi 5 menit atau kurang tidak mengubah `tanggal`. Entri yang dicatat beberapa menit sebelum atau sesudah tengah malam dengan jam HP yang sedikit meleset bisa tercatat di hari sebelahnya.
  - Kiriman ulang batas harian (misalnya karena balasan server hilang) menghasilkan waktu terkoreksi yang sedikit bergeser. Bila server membalas `diabaikan`, aplikasi menarik ulang dari awal tanpa perlu. Akibatnya hanya kerja tambahan.
  - Entri yang baru dicatat memakai `tanggal` dari HP sampai cek berkala berikutnya membawa `tanggal` dari server.
  - Balasan `diabaikan` untuk entri tidak pernah terjadi lagi. Bentuk balasan tetap sama supaya kontrak K-20 tidak berubah.

### Kontrak teknis (untuk kode server dan aplikasi)
- `POST /sync/entri`: setiap entri ditambah `dikirim_pada` (waktu dengan zona, seperti `diubah_pada`) dan `zona_waktu` (`+HH:MM` atau `-HH:MM`, antara −12:00 dan +14:00). Keduanya wajib; tanpa keduanya server membalas 422. Balasan tetap `{"diterima": [...], "diabaikan": [...]}`.
- `PUT /sync/pengaturan`: ditambah `dikirim_pada` (wajib). Balasan tetap `{"status": "diterima" | "diabaikan"}`.
- `GET /sync/perubahan`: bentuk balasan tidak berubah. `diubah_pada`, `dihapus_pada`, dan `tanggal` berisi hasil koreksi server.
- Entri yang dicatat sebelum aplikasi menyimpan zona waktu dikirim dengan zona waktu HP saat dikirim.

Sumber:
1. Airship, "Devices and Timestamps": https://www.airship.com/blog/devices-and-timestamps-seriously-though-wtf/

## K-24 Server OCR dan server sinkronisasi dijalankan terpisah
- Status: DIGANTIKAN oleh K-25 (2026-12-01)
- Keputusan:
  - Server OCR (folder `spike-ocr`, branch ocr-server) dan server sinkronisasi (folder `spike-sync`, branch spike-sync) tetap dua aplikasi terpisah. Masing-masing punya alamat dan deploy sendiri di Azure.
  - Deployment diagram menggambar dua node server: Server OCR (LayananOCR, LayananAkun) dan Server Sinkronisasi (LayananAkun, LayananSinkronisasi, PenyimpananServer). LayananAkun (server) ada di kedua node karena kedua server memeriksa login. Menggantikan node Server di K-15.
  - Penanganan risiko kode verifikasi login ada di dua server:
    - Kedua server memakai kode verifikasi token Google yang sama (`verifikasi_token_google` dan `akun_saat_ini`, disalin dari spike-sync ke spike-ocr).
    - Kedua server membaca client ID dari env var `GOOGLE_CLIENT_ID`, dengan nilai yang sama di kedua deploy.
    - Ubah kode login di kedua server dalam satu commit. Tulis komentar di kode login masing-masing server yang menyebut letak salinannya.
    - Kedua server punya test yang sama untuk login: token tidak sah dibalas 401.
  - Penanganan risiko dua alamat server:
    - Aplikasi membaca alamat server sinkronisasi dari `haigulaku.syncUrl` di `gradle.properties`. Bila kosong, build gagal dengan pesan yang menyebut pengaturan itu. Aplikasi tidak memakai alamat server OCR (`haigulaku.serverUrl`) sebagai pengganti.
    - PANDUAN.md masing-masing server mendaftar env var dan secret yang dibutuhkan server itu.
    - `GET /health` kedua server menyertakan `versi` (hash commit), supaya versi yang sedang berjalan bisa dicek. spike-sync menambahkannya dengan cara yang sama seperti spike-ocr.
    - Perubahan kontrak sinkronisasi dideploy ke server sinkronisasi bersamaan dengan rilis aplikasi yang memakainya, seperti di K-23. Deploy server OCR tidak perlu menunggu server sinkronisasi.
- Alasan:
  - Server terpisah tidak butuh perubahan kode server. Kedua server sudah punya Dockerfile sendiri, dan aplikasi sudah punya pengaturan alamat server sinkronisasi.
  - Deploy ulang server OCR, yang sering terjadi selama perbaikan parser, tidak me-restart server sinkronisasi.
  - Build yang gagal langsung terlihat oleh pengembang. Sebaliknya, kiriman sinkronisasi ke server OCR dibalas 404 tanpa pemberitahuan ke pengguna dan tertahan di antrean HP.
- Ditolak: menggabungkan kedua server menjadi satu aplikasi (main.py, test, requirements, dan halaman uji harus disatukan, merge harus menjaga kredit penulis spike-sync, dan setiap deploy ulang OCR ikut me-restart sinkronisasi; tidak sebanding dengan tenggat); kode login dalam satu paket bersama yang dipakai kedua server (menambah struktur untuk kode sekitar 20 baris).
- Konsekuensi dan keterbatasan:
  - Ada dua deploy di Azure, masing-masing dengan env var dan secret sendiri.
  - Penyimpanan permanen database server sinkronisasi tidak diputuskan di K-24. Saat ini database ada di `/tmp/sync.db` dan hilang setiap server sinkronisasi restart atau dideploy ulang.
  - Kedua server tetap bisa digabung nanti. Bila digabung, isi `haigulaku.syncUrl` dengan alamat yang sama seperti `haigulaku.serverUrl`.

## K-25 Sinkronisasi memakai Firebase Firestore
- Status: FINAL (2026-12-01)
- Keputusan:
  - Aplikasi menyimpan entri dan batas harian di Firebase Firestore, menggantikan penyimpanan lokal sendiri (Room) dan server sinkronisasi sendiri (spike-sync). Salinan Firestore di HP (cache offline) menjadi penyimpanan lokal, sehingga pencatatan tetap berjalan tanpa internet [1]. Firestore yang mengirim perubahan ke cloud saat ada internet dan menerima perubahan dari perangkat lain selama aplikasi terbuka.
  - Data disimpan per akun: satu dokumen untuk setiap entri, dengan id entri sebagai id dokumen, dan satu dokumen batas harian per akun.
  - Hapus entri menghapus dokumennya, tanpa tanda terhapus. Firestore menyampaikan penghapusan itu ke perangkat lain.
  - Entri tidak bisa diubah, jadi entri dari dua perangkat tidak bentrok. Untuk batas harian, perubahan yang terakhir sampai di cloud dipakai.
  - Aplikasi tidak menunggu balasan cloud setelah menyimpan. Layar membaca data di HP, yang langsung berubah setelah disimpan.
  - Login: aplikasi mengambil token Google seperti sebelumnya, lalu login ke Firebase Authentication dengan token itu. Aplikasi tidak lagi memanggil `POST /auth/google` di server OCR.
  - Server OCR tetap dipakai tanpa perubahan: `POST /ocr` wajib token Google, dan server memverifikasinya dengan kunci publik Google. Untuk server OCR, ini memilih Opsi 1 di K-13.
  - Aturan keamanan Firestore: setiap akun hanya bisa membaca dan menulis datanya sendiri. Entri hanya bisa dibuat dan dihapus, tidak bisa diubah. Pemeriksaan isi data di aturan keamanan diputuskan di K-26.
  - Server sinkronisasi (spike-sync) tidak dipakai lagi. Kodenya tetap ada di branch spike-sync.
  - Data uji di Room pada HP penguji tidak dipindahkan ke Firestore.
  - Menggantikan K-05, K-19, K-20, K-21, K-23, dan K-24 seluruhnya, serta bagian K-02, K-04, K-10, dan K-15 yang diberi tanda.
  - Diagram diperbarui sekaligus dalam satu perubahan (K-17). Firebase digambar sebagai layanan eksternal, sama seperti Google dan Open Food Facts. Firestore dan cache offline tidak digambar (K-01).
    - Deployment: node Perangkat Android, node Server OCR (LayananOCR, LayananAkun), dan node eksternal Open Food Facts, Google, dan Firebase. Aplikasi berkomunikasi langsung dengan Firebase.
    - Component: komponen sinkronisasi di aplikasi dan di server dihapus. PenyimpananLokal berhubungan dengan Firebase.
    - Class: LayananSinkronisasi (aplikasi dan server) dan PenyimpananServer dihapus. Firebase menjadi kelas eksternal. Atribut diubahPada, dihapusPada, dan tersinkron dihapus dari CatatanAsupan dan Pengaturan. Operasi usulan di K-20 tidak dipakai.
    - Sequence Sinkronisasi: LayananAsupan menyimpan ke PenyimpananLokal, Firebase menerima perubahan saat online, lalu perangkat lain menerima perubahan itu.
    - Sequence Login: Google memberi token, aplikasi login ke Firebase, lalu data akun terbaca dari Firebase (Pulihkan Data).
    - Activity Sinkronisasi: tanpa penanda dan tanpa cabang penanda tidak dikenal.
    - Use case: catatan Sinkronkan Data dan Pulihkan Data mengikuti bagian 5.
- Alasan:
  - Tenggat 3 Desember 2026. Logika sinkronisasi K-20 sampai K-24 (penanda, pembagian halaman, aturan gabung, penanda tidak dikenal, koreksi jam HP, dan dua server) sulit dipertahankan. Server sinkronisasi juga belum dideploy, dan databasenya belum permanen.
  - Aplikasi yang bisa dirilis lebih penting daripada memakai kode server yang sudah dibuat.
  - Firestore sudah menyediakan penyimpanan offline, antrean kirim, coba ulang, penerimaan perubahan dari perangkat lain, dan pemulihan di HP baru. Kode sinkronisasi buatan sendiri sekitar 1.000 baris (server dan aplikasi, tanpa test) tidak diperlukan lagi.
  - Hanya batas harian yang bisa bentrok, karena entri tidak bisa diubah. Karena itu, "perubahan terakhir yang sampai di cloud dipakai" sudah cukup.
  - Menghapus dokumen membuat isi entri yang dihapus (data kesehatan) tidak tersimpan lagi di cloud. Aturan keamanannya juga lebih sederhana daripada tanda terhapus.
  - Firestore bisa dibuat di Jakarta (asia-southeast2) dan mengenkripsi semua data sebelum ditulis ke disk [2]. Server sinkronisasi sebelumnya ada di India dan menyimpan database tanpa enkripsi.
- Ditolak: tetap memakai server spike-sync (perlu deploy, database permanen, dan aturan gabung yang belum diuji di HP sebelum tenggat); server sendiri untuk satu perangkat saja (antrean dan pemulihan tetap harus dibuat sendiri); Android Auto Backup (harus diaktifkan pengguna dan tidak berjalan setiap ada perubahan); Room tetap dipakai dengan Firestore sebagai cadangan (data harus disamakan dua arah antara Room dan Firestore, sehingga aturan gabung kembali); tanda terhapus untuk hapus entri (isi entri tetap tersimpan di cloud, dan setiap pencarian perlu menyaring entri terhapus).
- Konsekuensi dan keterbatasan:
  - Perubahan batas harian yang dibuat offline di satu HP bisa menimpa perubahan yang lebih baru dari HP lain, bila kiriman offline itu sampai belakangan.
  - Bila dua HP yang sama-sama offline mengoreksi entri yang sama (hapus lalu input ulang), kedua entri pengganti tersimpan. Total harian terlalu besar sampai pengguna menghapus salah satunya di histori.
  - Tulisan yang ditolak aturan keamanan dibatalkan di HP tanpa pesan. Karena itu, aplikasi wajib memeriksa data dengan batas yang sama sebelum menyimpan.
  - Hapus entri tidak bisa dibatalkan.
  - Sinkronisasi hanya berjalan selama aplikasi terbuka. Sinkronisasi saat aplikasi tidak dibuka tetap future work (bagian 7).
  - Data kesehatan disimpan di layanan Google (Firebase). Tulis ini di dokumen keamanan dan privasi. Kebijakan privasi tetap belum ditentukan (bagian 8).
  - Aplikasi bergantung pada Firebase. Pindah penyimpanan berarti menulis ulang PenyimpananLokal.
  - Versi debug yang melewati login dihapus, karena aturan keamanan menolak data tanpa login. Ini sesuai bagian 4: login wajib.
  - Kuota gratis Firestore per hari: 50.000 baca, 20.000 tulis, dan 20.000 hapus, dengan data tersimpan 1 GiB [3]. Jumlah ini cukup untuk uji kelompok.
  - Perilaku saat HP lama offline (penghapusan dari HP lain tetap diterima setelah online) belum diuji. Uji di HP ada di todo K-25.

Sumber:
1. Firebase, "Access data offline": https://firebase.google.com/docs/firestore/manage-data/enable-offline
2. Google Cloud, "Server-side encryption, Firestore": https://docs.cloud.google.com/firestore/native/docs/server-side-encryption
3. Google Cloud, "Quotas and limits, Firestore": https://docs.cloud.google.com/firestore/quotas

## K-26 Pemeriksaan isi data di aturan keamanan Firestore
- Status: FINAL (2026-12-01)
- Masalah: aplikasi membatasi karbohidrat entri 0 sampai 1000 g (K-27). Namun, siapa pun yang login bisa menulis ke Firestore tanpa lewat aplikasi, memakai token akunnya sendiri. Aturan per akun di K-25 membuat orang itu hanya bisa mengubah datanya sendiri.
- Opsi A: aturan keamanan hanya memeriksa pemilik akun. Paling sederhana. Batas angka hanya dijaga aplikasi.
- Opsi B: aturan keamanan juga memeriksa isi: field yang boleh ada, karbohidrat 0 sampai 1000 g (K-27), panjang nama makanan, jenis batas, dan nilai batas kustom. Batas di aplikasi dan aturan keamanan harus selalu sama (konsekuensi K-25). Angka panjang nama (100 huruf, dari server spike-sync) belum diputuskan.
- Keputusan: Opsi B. Aturan keamanan memeriksa field yang boleh ada, karbohidrat entri 0 sampai 1000 g (K-27, bukan lebih dari 0), nama makanan paling banyak 100 huruf, jenis batas (standar atau kustom), dan nilai batas kustom lebih dari 0 sampai 1000 g. Tulisan yang tidak lolos ditolak Firestore.
- Alasan: data yang tidak lewat aplikasi tetap diperiksa di cloud, sehingga data rusak tidak terbaca oleh aplikasi di HP lain milik akun yang sama. Ini juga sesuai prinsip memeriksa input di sisi server (materi Security and Privacy). Angka 100 huruf sama dengan yang sudah dipakai aplikasi saat mengirim nama.
- Ditolak: Opsi A (data dengan isi aneh bisa masuk dan terbaca aplikasi).
- Konsekuensi: aplikasi memeriksa angka dan panjang nama yang sama sebelum menyimpan, karena tulisan yang ditolak dibatalkan di HP tanpa pesan (K-25).

## K-27 Jumlah karbohidrat entri 0 sampai 1000 g
- Status: FINAL (2026-12-01)
- Keputusan:
  - Jumlah karbohidrat satu entri boleh 0 sampai 1000 g. Angka negatif dan angka lebih dari 1000 g ditolak, dan pengguna diberi pesan.
  - Produk atau makanan 0 g (misalnya air mineral) boleh dicatat dari metode input mana pun, termasuk scan barcode dan scan label gizi.
  - Aturan ini hanya untuk entri. Batas asupan kustom tetap harus lebih dari 0 (bagian 4).
- Alasan: sebelumnya aplikasi menolak entri 0 g tanpa keputusan tertulis. Pengguna mungkin tetap ingin mencatat makanan atau minuman 0 g di histori. Angka paling besar 1000 g sudah dipakai aplikasi.
- Konsekuensi: pesan "Isi angka lebih dari 0" di input manual dan tulisan "tidak perlu dicatat" untuk produk 0 g di layar scan diganti. Entri 0 g tidak mengubah total harian.
