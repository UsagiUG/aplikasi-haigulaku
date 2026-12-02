# Menyambungkan HaiGulaku ke Supabase

## 1. Buat tabel dan aturan akses
1. Supabase, **SQL Editor**, **New query**.
2. Tempel seluruh isi `supabase/schema.sql`, lalu **Run**.
   Ini membuat tabel `vaults` (RLS aktif: tiap pengguna hanya bisa mengakses barisnya sendiri) dan fungsi `delete_my_account()`.

## 2. Isi kunci di aplikasi
Salin `.env.example` menjadi **`.env.local`** (di folder proyek), isi:
```
VITE_SUPABASE_URL=https://kode-proyekmu.supabase.co
VITE_SUPABASE_KEY=sb_publishable_...
```
Hanya **Project URL** dan **Publishable key**. Jangan pernah memakai Secret / service_role key di aplikasi.
Setelah mengubah `.env.local`, jalankan ulang `npm run dev`.

## 3. Pengaturan Auth (untuk demo)
Authentication, Providers, Email: matikan **Confirm email** agar pendaftaran langsung masuk. Jika dibiarkan aktif, aplikasi meminta pengguna mengonfirmasi email dulu, lalu membuat PIN setelah masuk.

## 4. Uji
```
npm install
npm test
npm run dev
```
1. Daftar akun baru (email, kata sandi, PIN, persetujuan). Cek **Table Editor, vaults**: ada 1 baris, kolom `vault` berupa teks acak (terenkripsi).
2. Catat makanan, lihat status `☁️ Tersinkron`.
3. Keluar lalu masuk lagi: email, kata sandi, lalu PIN. Data kembali.
4. Matikan internet, catat sesuatu (status `📴 Offline`), nyalakan lagi: status kembali `Tersinkron`.

## 5. Android
```
npm run android:sync
```
lalu Run di Android Studio. Nilai `.env.local` ikut tertanam saat build.

## Catatan
- Proyek gratis Supabase dijeda setelah 1 minggu tanpa aktivitas: buka dashboard sebelum demo.
- Paket gratis tidak punya backup otomatis. Salinan lokal di perangkat berfungsi sebagai cadangan kedua.
- Lupa PIN tidak bisa dipulihkan (server tidak bisa membaca data). Layar PIN menyediakan "Lupa PIN?" untuk menghapus akun dan mendaftar ulang.
