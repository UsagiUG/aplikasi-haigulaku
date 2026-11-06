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
  - **Scan Barcode Produk**. Data kandungan gizi produk diambil dari database OFF. Jika barcode tidak ditemukan atau pengambilan data gagal, pengguna dapat beralih ke **Scan Label Gizi (OCR)**.
  - **Cari Menu** makanan.
  - **Input Karbohidrat Manual**.
- **Lihat Peringatan Batas**: muncul jika asupan melebihi batas harian.
- **Lihat Dashboard Total Harian**: melihat total asupan hari ini.
- **Lihat Histori Asupan**: melihat riwayat pencatatan. Dari sini pengguna dapat memilih **Hapus Entri Histori**.
- **Atur Batas Asupan Harian**: menentukan batas asupan per hari.
- **Sinkronkan Data**: berjalan otomatis setelah pencatatan, penghapusan, atau perubahan batas, tanpa dipicu langsung oleh pengguna.

Pengguna dapat membatalkan proses dan kembali ke halaman utama kapan saja.
