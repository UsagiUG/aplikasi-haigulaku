# Percobaan OCR label gizi HaiGulaKu (spike ±1–1,5 jam)

Tujuan: membuktikan bahwa foto tabel **Informasi Nilai Gizi** dari HP bisa dibaca jadi angka
**takaran saji, karbohidrat total, dan sajian per kemasan**, lewat server yang sudah jalan
(`haigulaku-api`). Mesin OCR: **Azure AI Vision Read API v3.2**, tier gratis F0 (tersedia di semua region, termasuk India).

Ini sesuai rancangan di `software-requirements/spec.md`: OCR selalu lewat server, kunci API pihak ketiga hanya di server.

Isi folder: `main.py` (server lama + endpoint `/ocr`), `ocr_parse.py` (pengambil angka dari teks OCR),
`requirements.txt`, `Dockerfile`, dan 2 file tes. Tes otomatis: 31 tes lulus (`python -m pytest` dari folder ini),
mencakup parser untuk tabel yang terpecah kolom, desimal koma, "<1 g", "2O g" jadi 20, label berbentuk paragraf, gula sengaja tidak dibaca,
angka %AKG tidak dipakai, sajian per kemasan desimal (27,5); endpoint menolak file bukan gambar (415) dan file >6 MB (413),
mengubah HEIC ke JPEG, pengiriman sampel, dan menolak `/ocr` tanpa token Google yang sah (401) sebelum Azure dipanggil.
Yang **tidak** dicakup tes otomatis: panggilan sungguhan ke Azure dan foto label asli. Itu tugas spike ini.

> Catat jam mulai dan selesai, dan isi tabel hasil di Langkah 5. Itu bahan keputusan "OCR masuk atau dipotong".

## Biaya
- Azure AI Vision **F0 (gratis)**: 5.000 foto/bulan, maks 20 foto/menit. Lebih dari itu ditolak (bukan ditagih).
- Satu langganan hanya boleh punya **satu** resource Computer Vision F0. Kalau Langkah 2 error karena itu, ganti `F0` jadi `S1`
  (sekitar $1 per 1.000 foto, dipotong dari kredit Student).
- Foto **tidak disimpan** di server (cukup dikirim ke Azure lalu dibuang).

## Langkah 0 — Prasyarat
- Repo sudah di-clone ke laptop; semua perintah dijalankan dari folder `spike-ocr`. Docker Desktop jalan.
- Pakai **satu jendela PowerShell** dari Langkah 1 sampai 4, karena nilai `$nama`, `$ep`, `$key`, `$img` disimpan di jendela itu.

## Langkah 1 — Login Azure
Tidak ada yang perlu diganti.
```powershell
az login
az account show --query name -o tsv
```
(Seperti waktu spike server: kalau diminta, pakai `--tenant` dan MFA.)

## Langkah 2 — Buat resource Azure AI Vision
Tidak ada yang perlu diganti. Nama resource dibuat otomatis dengan angka acak (harus unik di seluruh Azure).
Perintah kedua mendaftarkan layanan Cognitive Services di langgananmu (cukup sekali). **Wajib**: tanpa ini semua region gagal
dengan pesan `RequestDisallowedByAzure` yang menyesatkan (terjadi 2026-11-27; setelah didaftarkan, berhasil di `eastasia`).
Perintah ketiga mencoba region satu per satu, mulai dari India (yang berhasil waktu spike server), dan berhenti di yang pertama berhasil.
```powershell
$nama = "haigulaku-vision-" + (Get-Random -Maximum 99999); $nama
```
```powershell
az provider register --namespace Microsoft.CognitiveServices --wait
```
```powershell
foreach ($r in "centralindia","southindia","westindia","southeastasia","eastasia","japaneast","koreacentral","australiaeast","eastus","westus2","westeurope") { Write-Host "coba $r"; az cognitiveservices account create -n $nama -g rg-haigulaku --kind ComputerVision --sku F0 -l $r --custom-domain $nama --yes -o none; if ($LASTEXITCODE -eq 0) { Write-Host "BERHASIL di $r"; break } }
```
Kalau semua region tetap gagal, baca **pesan error** dari region `centralindia`, karena penyebabnya bisa lain
(misalnya sudah punya resource F0: ganti `F0` jadi `S1`).

Ambil alamat dan kunci (kunci tidak ditampilkan, hanya disimpan di variabel `$key`):
```powershell
$ep = az cognitiveservices account show -n $nama -g rg-haigulaku --query properties.endpoint -o tsv; $ep
$key = az cognitiveservices account keys list -n $nama -g rg-haigulaku --query key1 -o tsv
```
`$ep` harus berbentuk `https://haigulaku-vision-12345.cognitiveservices.azure.com/`.

## Langkah 3 — Build & push image v2
Tidak ada yang perlu diganti. Nama image diambil dari app yang sedang jalan (`.../haigulaku-spike:v1`) lalu diganti jadi `:v2`.
```powershell
$img = (az containerapp show -n haigulaku-api -g rg-haigulaku --query "properties.template.containers[0].image" -o tsv) -replace ':[^:/]+$', ':v2'; $img
```
Lalu, dari dalam folder `spike-ocr`:
```powershell
docker build --platform linux/amd64 -t $img .
docker push $img
```

## Langkah 4 — Pasang kunci sebagai secret + deploy v2
Tidak ada yang perlu diganti. Perhatian, teks huruf besar berikut **diketik persis apa adanya** (bukan placeholder):
`AZURE_VISION_ENDPOINT` dan `AZURE_VISION_KEY` (nama env var yang dibaca server).
```powershell
az containerapp secret set -n haigulaku-api -g rg-haigulaku --secrets "vision-key=$key" -o none
az containerapp update -n haigulaku-api -g rg-haigulaku --image $img --set-env-vars "AZURE_VISION_ENDPOINT=$ep" "AZURE_VISION_KEY=secretref:vision-key" --query properties.configuration.ingress.fqdn -o tsv
```
Kunci disimpan sebagai **secret** Container Apps, jadi tidak terlihat sebagai teks biasa di pengaturan env var
(poin bagus untuk materi Security & Privacy). `GOOGLE_CLIENT_ID` yang lama tetap ada.

Buka `https://<fqdn>/health` dari HP (`<fqdn>` = alamat yang dicetak perintah terakhir, sama dengan alamat spike server).
Harus muncul `"ocr_set": true`.

## Langkah 5 — Uji dari HP dengan label asli
Buka `https://<fqdn>/ocr` di HP → **Login Google** → **Ambil / pilih foto** → foto tabel Informasi Nilai Gizi.
Tombol foto baru muncul setelah login, karena `POST /ocr` wajib membawa ID token Google (spec bagian 2: OCR hanya untuk
pengguna yang sudah login). Token hanya disimpan di memori halaman; menutup atau memuat ulang halaman berarti login lagi.
Halaman menampilkan 3 angka, waktu proses, dan (di "Teks mentah") semua teks yang terbaca.
Tombol **Salin laporan** (muncul setelah setiap percobaan, berhasil maupun gagal) menyalin versi, browser, info file, status,
teks OCR, hasil parser, dan posisi baris sekali tekan. Tempel di laporan bug atau chat tim.

Coba ±10 produk yang beragam, lalu isi tabel ini (bandingkan dengan label aslinya):

| # | Produk | Kemasan (kotak datar / botol melengkung / plastik mengkilap / tabel kecil) | Takaran saji benar? | Karbo benar? | Waktu total |
|---|--------|------|----|----|----|
| 1 |  |  |  |  |  |

Tips foto: tabel memenuhi layar, lurus (tidak miring), tidak ada pantulan lampu, fokus tajam.
Untuk botol melengkung, coba juga foto ulang setelah memutar botol supaya tabel menghadap kamera.

Kalau gagal:
- `HTTP 503 ... belum diset` → Langkah 4 belum masuk; cek `/health`.
- Halaman menulis "Sesi login habis atau ditolak" (HTTP 401) → masa berlaku token habis; tekan tombol login lagi, lalu pilih foto lagi.
  Kalau tetap 401 tepat setelah login, cek `client_id_set` di `/health` dan log server (alasan penolakan token dicatat di sana).
- `HTTP 502 Azure Vision menolak (401)` → kunci salah; ulangi `$key = ...` dan `secret set`, lalu `update` lagi.
- `HTTP 502 ... (429)` → lebih dari 20 foto/menit (batas F0); tunggu sebentar.
- Angka "tidak terbaca" padahal ada di "Teks mentah" → OCR-nya berhasil, parser-nya yang perlu diperbaiki.
  Tekan **Salin laporan**, simpan bersama fotonya; parser diperbaiki dan label itu dijadikan tes baru.
- Log server: `az containerapp logs show -n haigulaku-api -g rg-haigulaku --tail 50`

## Update server setiap ada perubahan kode
Semua dari folder `spike-ocr` di repo ini, tidak ada yang perlu diganti.

**Aturan versi:** versi server = **hash commit git terakhir yang mengubah kode server**
(`main.py`, `ocr_parse.py`, `requirements.txt`, `Dockerfile`), mis. `a1b2c3d`. Hash yang sama dipakai untuk
tag image di Docker Hub dan untuk `versi` di `/health`. Commit yang hanya mengubah panduan atau tes **tidak**
mengubah versi, jadi server tidak perlu di-build ulang. Jangan pakai tag `latest`.

**Setiap kali ada perubahan kode server:**
Perintah di bawah boleh dijalankan dari folder mana pun **di dalam repo** (folder utama atau `spike-ocr`),
karena lokasi `spike-ocr` dihitung otomatis lewat `$d`.
1. Ambil kode terbaru:
```powershell
git pull
git log --oneline -3
```
2. Hitung versi dan bandingkan dengan image yang sedang jalan di Azure.
   Kalau ada perubahan kode server yang belum di-commit, versi diberi akhiran `-dirty-<tanggal-jam>` sebagai peringatan.
```powershell
$d = Join-Path (git rev-parse --show-toplevel) "spike-ocr"
$files = "main.py","ocr_parse.py","requirements.txt","Dockerfile"
$v = git -C $d log -1 --format=%h -- $files
if (-not $v) { throw "Versi kosong: jalankan dari dalam folder repo" }
if (git -C $d status --porcelain -- $files) { $v += "-dirty-" + (Get-Date -Format 'MMddHHmm') }
$now = az containerapp show -n haigulaku-api -g rg-haigulaku --query "properties.template.containers[0].image" -o tsv
$img = $now -replace ':[^:/]+$', ":$v"
"jalan: $now"; "baru:  $img"
```
   Kalau `jalan` dan `baru` sama, server sudah versi terbaru: **berhenti di sini**.
3. Build & push, lalu ganti image di Azure (secret dan env var tetap tersimpan, tidak perlu diulang).
   Teks huruf besar `VERSI` diketik persis apa adanya (nama build-arg, bukan placeholder):
```powershell
docker build --platform linux/amd64 --build-arg VERSI=$v -t $img $d
docker push $img
az containerapp update -n haigulaku-api -g rg-haigulaku --image $img -o none
```
4. Cek di HP: `https://<fqdn>/health` → `versi` harus sama dengan `$v`.
   Versi juga tampil di atas halaman `/ocr`. Kalau beda, server masih menjalankan build lama.
   `versi` = `dev` berarti image di-build tanpa `--build-arg VERSI=...`.
   Kode persisnya bisa dilihat dengan `git show <versi>` (tanpa akhiran `-dirty`).

Cek cepat lainnya:
- Image yang sedang dipakai Azure: `az containerapp show -n haigulaku-api -g rg-haigulaku --query "properties.template.containers[0].image" -o tsv`
- Image di laptop: `docker images haigulaku-spike` (boleh dihapus yang lama; Azure mengambil dari Docker Hub, bukan dari laptop).
- Kalau `docker push` menolak karena login: `docker login`.
- Tidak perlu diulang: Langkah 1 (kecuali sesi `az` habis), Langkah 2, dan `secret set`.

## Pengumpulan sampel lewat server (opsional, sekali setup)
Tester tidak perlu kirim apa-apa lewat WA. Setelah hasil OCR keluar, halaman `/ocr` menampilkan kotak
**nama produk** + **angka yang benar** + **Passcode** + tombol **Kirim sebagai sampel**. Server menyimpan ke Azure Blob Storage
(container private) satu folder per sampel: `foto.jpg`, `foto-asli.heic` (kalau aslinya HEIC), `sampel.json`
(laporan, waktu di HP, versi server, angka benar). Foto hanya disimpan kalau tombol ditekan.

**Setup sekali.** Pakai satu jendela PowerShell. Sebelum menjalankan, ganti satu hal:
- `ISI-PASSCODE` → passcode yang akan dibagikan ke tim (bebas, mis. `gizi-k3-2811`; tanpa spasi).

Teks huruf besar `SAMPEL_CONN` dan `SAMPEL_PASSCODE` **diketik persis apa adanya** (nama env var, bukan placeholder).
```powershell
az provider register --namespace Microsoft.Storage --wait
$st = "haigulakusampel" + (Get-Random -Maximum 99999); $st
foreach ($r in "eastasia","southeastasia","centralindia","southindia","japaneast","koreacentral") { Write-Host "coba $r"; az storage account create -n $st -g rg-haigulaku -l $r --sku Standard_LRS --allow-blob-public-access false --min-tls-version TLS1_2 -o none; if ($LASTEXITCODE -eq 0) { Write-Host "BERHASIL di $r"; break } }
$conn = az storage account show-connection-string -n $st -g rg-haigulaku --query connectionString -o tsv
az storage container create -n sampel --connection-string $conn -o none
$passcode = "ISI-PASSCODE"
az containerapp secret set -n haigulaku-api -g rg-haigulaku --secrets "sampel-conn=$conn" "sampel-passcode=$passcode" -o none
az containerapp update -n haigulaku-api -g rg-haigulaku --set-env-vars "SAMPEL_CONN=secretref:sampel-conn" "SAMPEL_PASSCODE=secretref:sampel-passcode" -o none
```
Cek `https://<fqdn>/health` → `"sampel_set": true` (butuh server versi yang punya fitur ini). Bagikan passcode ke tim.
Kalau semua region gagal, baca pesan error region `eastasia`.

**Unduh semua sampel** (kapan saja, jendela PowerShell baru boleh; tidak ada yang perlu diganti).
Jalankan dari folder **di luar repo**, supaya foto sampel tidak ikut ter-commit:
```powershell
$st = az storage account list -g rg-haigulaku --query "[?starts_with(name,'haigulakusampel')].name | [0]" -o tsv
$conn = az storage account show-connection-string -n $st -g rg-haigulaku --query connectionString -o tsv
New-Item -ItemType Directory -Force sampel-ocr\server | Out-Null
az storage blob download-batch -s sampel -d sampel-ocr\server --connection-string $conn --overwrite -o none
```
Hasilnya `sampel-ocr\server\<tanggal-jam>-<nama-produk>-<id>\...`. Mengunduh ulang aman: `--overwrite` menimpa sampel yang sudah ada (tanpa itu, `az` berhenti di file pertama yang sudah ada).

**Hapus semua sampel** setelah uji selesai (janji di halaman uji). Tidak ada yang perlu diganti:
```powershell
$st = az storage account list -g rg-haigulaku --query "[?starts_with(name,'haigulakusampel')].name | [0]" -o tsv
az storage account delete -n $st -g rg-haigulaku --yes
az containerapp update -n haigulaku-api -g rg-haigulaku --remove-env-vars SAMPEL_CONN SAMPEL_PASSCODE -o none
az containerapp secret remove -n haigulaku-api -g rg-haigulaku --secret-names sampel-conn sampel-passcode -o none
```

## Kriteria keputusan
- **OCR layak masuk** kalau dari foto yang baik (kotak datar, terang) **karbohidrat total benar di ≥ 7 dari 10**,
  dan waktu total ≤ ±5 detik. Kemasan sulit boleh gagal, karena aplikasi tetap meminta pengguna mengonfirmasi
  (dan bisa mengedit) angka sebelum disimpan, sesuai requirements.
- Kalau teks mentah sudah benar tapi parser sering salah → OCR layak, parser yang perlu dikerjakan.
- Kalau teks mentah pun sering kacau → pertimbangkan potong fitur OCR (tetap ada barcode + input manual).

## Bersih-bersih (kalau OCR tidak dipakai)
```powershell
az cognitiveservices account delete -n $nama -g rg-haigulaku
```
Kalau jendela PowerShell sudah ditutup, cari namanya dulu: `az cognitiveservices account list -g rg-haigulaku --query [].name -o tsv`.
Menghapus seluruh `rg-haigulaku` (Langkah 7 spike server) juga ikut menghapus resource ini, termasuk storage sampel.

## Catatan untuk aplikasi akhir
- Endpoint `/ocr` sudah **wajib login** (spec bagian 2: OCR hanya untuk pengguna yang login): tanpa header
  `Authorization: Bearer <ID token Google>` yang sah, server membalas 401 sebelum gambar dikirim ke Azure.
  Aplikasi Android sudah mengirim header ini dan menangani 401. Catatan: token Google sah dari akun Google mana pun
  diterima, karena login dasar (nama, email, profil) tidak dibatasi daftar penguji di mode Testing OAuth.
- Aplikasi Android cukup memotret, memperkecil foto (±2000 px, JPEG), lalu `POST` byte gambar ke `/ocr`.
  Semua logika OCR dan parser tetap di server (Python), jadi bisa diuji dengan pytest.
- Foto HEIC/HEIF (format default kamera sebagian HP, mis. Samsung dengan "Gambar efisiensi tinggi") tidak bisa dibuka
  browser dan tidak diterima Azure. Server mengubah HEIC ke JPEG sendiri (pillow-heif); aplikasi tetap sebaiknya kirim JPEG.
