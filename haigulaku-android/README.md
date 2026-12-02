# 📱 Nama Proyek

Aplikasi berbasis **Vite**, **TypeScript**, **Tailwind CSS**, **Supabase**, dan **Capacitor** yang dirancang untuk memberikan pengalaman penggunaan yang cepat, modern, dan responsif.

---

# ✨ Fitur

- Tampilan antarmuka yang responsif
- Integrasi dengan Supabase
- Mendukung autentikasi pengguna
- Struktur kode yang mudah dikembangkan
- Dukungan build untuk Android menggunakan Capacitor
- Pengembangan yang cepat menggunakan Vite

---

# 🛠️ Teknologi yang Digunakan

- Vite
- TypeScript
- Tailwind CSS
- Supabase
- Capacitor
- Node.js

---

# 📂 Struktur Proyek

```text
.
├── docs/               # Dokumentasi proyek
├── scripts/            # Script pendukung
├── src/                # Kode sumber aplikasi
├── supabase/           # Konfigurasi Supabase
├── README-ANDROID.md   # Panduan build Android
├── index.html
├── package.json
├── vite.config.ts
├── tailwind.config.js
├── tsconfig.json
└── capacitor.config.ts
```

---

# 🚀 Cara Menjalankan Proyek

## 1. Clone Repository

```bash
git clone https://github.com/username/nama-repository.git
cd nama-repository
```

## 2. Install Dependency

```bash
npm install
```

## 3. Konfigurasi Environment

Buat file **.env** pada direktori utama proyek.

Contoh:

```env
VITE_SUPABASE_URL=URL_SUPABASE_ANDA
VITE_SUPABASE_ANON_KEY=ANON_KEY_SUPABASE_ANDA
```

## 4. Jalankan Mode Pengembangan

```bash
npm run dev
```

Aplikasi akan berjalan di:

```text
http://localhost:5173
```

---

# 📦 Build Produksi

Untuk membuat versi produksi:

```bash
npm run build
```

Hasil build akan tersimpan pada folder:

```text
dist/
```

Untuk melihat hasil build:

```bash
npm run preview
```

---

# 📱 Build Android

Jika menggunakan Capacitor:

```bash
npm run build
npx cap sync
npx cap open android
```

Panduan lebih lengkap dapat dilihat pada file **README-ANDROID.md**.

---

# 📁 Dokumentasi

Dokumentasi tambahan tersedia pada folder:

```text
docs/
```

---

# 🤝 Kontribusi

Kontribusi sangat terbuka.

Langkah-langkah:

1. Fork repository.
2. Buat branch baru.
3. Lakukan perubahan.
4. Commit perubahan.
5. Push ke repository.
6. Buat Pull Request.

---

# 📄 Lisensi

Proyek ini menggunakan lisensi **MIT License**.

---

# 👨‍💻 Pengembang

**Muhammad Manarul Hidayat**

Terima kasih telah mengunjungi repository ini. Semoga proyek ini bermanfaat dan dapat menjadi referensi maupun dasar pengembangan aplikasi selanjutnya.
