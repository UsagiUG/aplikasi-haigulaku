# Percobaan deploy server HaiGulaKu (spike 2–3 jam)

Tujuan: (a) server FastAPI di Docker jalan di **Azure Container Apps**, bisa dibuka lewat HTTPS dari HP;
(b) server memverifikasi **Google ID token asli** dan membalas id akun + email.

Isi folder ini: `main.py`, `requirements.txt`, `Dockerfile`. Sudah diuji lokal
(`/health` jalan, token palsu ditolak 401, input aneh ditolak 422).
Server ini dilanjutkan dengan fitur OCR di folder `spike-ocr` (yang di-deploy sekarang adalah versi `spike-ocr`).

> Catat jam mulai dan selesai tiap langkah, dan langkah mana yang bikin macet. Itu bahan keputusan "pakai server atau tidak".

## Biaya
- Image disimpan di **Docker Hub (gratis, publik)**, jadi tidak perlu Azure Container Registry (ACR Basic ± $5/bulan).
  Image ini tidak berisi rahasia apa pun (Client ID Google bukan rahasia).
- Container Apps (Consumption) punya jatah gratis bulanan 180.000 vCPU-detik + 2 juta request, dan app ini
  **scale to zero** saat sepi. Untuk spike praktis $0.
- `az containerapp up` juga membuat Log Analytics workspace (bayar per GB log; log kita sangat kecil).
- Semua dipotong dari kredit Azure for Students, bukan kartu. Hapus semua di akhir dengan Langkah 7 kalau tidak dipakai.

## Langkah 0 — Prasyarat (di laptop)
- Docker Desktop jalan, akun Docker Hub, Azure CLI (`az --version`).
- Repo sudah di-clone ke laptop.

## Langkah 1 — Build & push image ke Docker Hub
Ganti `USERDOCKER` dengan username Docker Hub kamu.
```bash
cd spike-server
docker login
# --platform penting kalau laptop Mac M1/M2/M3 (ARM); di Windows/Intel tidak masalah tetap ditulis
docker build --platform linux/amd64 -t USERDOCKER/haigulaku-spike:v1 .
docker push USERDOCKER/haigulaku-spike:v1
```
Opsional uji lokal: `docker run --rm -p 8000:8000 USERDOCKER/haigulaku-spike:v1` lalu buka http://localhost:8000/health

## Langkah 2 — Siapkan Azure
```bash
az login
az account show --query name -o tsv          # pastikan "Azure for Students"
az extension add --name containerapp --upgrade
az provider register --namespace Microsoft.App
az provider register --namespace Microsoft.OperationalInsights
az group create -n rg-haigulaku -l southeastasia
```
Kalau muncul error *RequestDisallowedByPolicy* / region tidak diizinkan (langganan Student sering membatasi region),
ganti `southeastasia` dengan region lain (mis. `eastasia`, `japaneast`, `australiaeast`) di sini dan di Langkah 3.

## Langkah 3 — Deploy ke Container Apps
Langganan Student hanya mengizinkan beberapa region, dan daftarnya tidak bisa dilihat. Perintah PowerShell ini
mencoba region satu per satu dan berhenti di yang pertama berhasil. Log Analytics dilewati (`--logs-destination none`),
karena tidak perlu dan lebih hemat:
```powershell
foreach ($r in "centralindia","southindia","southeastasia","eastasia","japaneast","koreacentral","australiaeast","eastus","westus2","westeurope") { Write-Host "coba $r"; az containerapp env create -n env-haigulaku -g rg-haigulaku -l $r --logs-destination none -o none; if ($LASTEXITCODE -eq 0) { Write-Host "BERHASIL di $r"; break } }
```
Lalu buat app-nya (sekaligus mencetak alamat `<fqdn>`):
```powershell
az containerapp create -n haigulaku-api -g rg-haigulaku --environment env-haigulaku --image docker.io/USERDOCKER/haigulaku-spike:v1 --ingress external --target-port 8000 --query properties.configuration.ingress.fqdn -o tsv
```
`USERDOCKER` = username Docker Hub kamu (huruf kecil). Di PowerShell, perintah panjang ditulis dalam satu baris.

Buka `https://<fqdn>/health` **dari HP**. Harus muncul `{"status":"ok","client_id_set":false}`.
✅ Target (a) tercapai di sini. Request pertama bisa lambat ±10–20 detik (bangun dari scale-to-zero), itu normal.

## Langkah 4 — Buat OAuth Client ID di Google Cloud Console
1. https://console.cloud.google.com → buat project baru, mis. `haigulaku`.
2. Menu **Google Auth Platform** (dulu "OAuth consent screen") → *Get started*:
   nama app `HaiGulaKu`, email kamu, Audience **External**, selesai.
3. **Audience** → biarkan status *Testing*, tambahkan email Google kamu di *Test users*.
4. **Clients** → *Create client* → tipe **Web application**.
   - *Authorized JavaScript origins*: `https://<fqdn>` (tanpa garis miring di akhir).
   - Tidak perlu redirect URI.
5. Salin **Client ID** (`....apps.googleusercontent.com`). Client *secret* tidak dipakai, jangan dibagikan.

Catatan untuk nanti: aplikasi Android (Credential Manager) akan memakai **Client ID Web yang sama** ini sebagai
`serverClientId`, ditambah satu client tipe Android (package name + SHA-1). Jadi kerja langkah ini tidak terbuang.

## Langkah 5 — Pasang Client ID ke server
```bash
az containerapp update -n haigulaku-api -g rg-haigulaku --set-env-vars GOOGLE_CLIENT_ID=xxxxxxxx.apps.googleusercontent.com
```
Cek `https://<fqdn>/health` → `client_id_set: true`.

## Langkah 6 — Uji dari HP
Buka `https://<fqdn>/` di HP → tekan tombol **Sign in with Google** → pilih akun.
Hasil yang diharapkan:
```
HTTP 200
{ "sub": "1234567890...", "email": "kamu@gmail.com", "name": "..." }
```
`sub` adalah id akun Google yang stabil; itu yang nanti jadi kunci user di database.
✅ Target (b) tercapai.

Kalau gagal:
- Tombol tidak muncul / error `origin_mismatch` → origin di Langkah 4 tidak sama persis dengan `https://<fqdn>`. Perubahan di Google bisa butuh 5 menit.
- `HTTP 401 ID token tidak sah` → Client ID di env var beda dengan yang di halaman; lihat log:
  `az containerapp logs show -n haigulaku-api -g rg-haigulaku --tail 50`
- `access_denied` → email kamu belum ada di *Test users*.

## Langkah 7 — Bersih-bersih (setelah selesai / kalau tidak lanjut pakai server)
```bash
az group delete -n rg-haigulaku --yes --no-wait
```
Ini menghapus app, environment, dan Log Analytics sekaligus. Kalau server jadi dipakai, biarkan saja (scale to zero).

## Apa yang sudah dibuktikan kalau semua hijau
- Alur deploy Docker → Azure → HTTPS bekerja (sertifikat HTTPS otomatis dari Azure).
- Server bisa memastikan identitas user dari token Google (tanda tangan, masa berlaku, issuer, audience, email_verified dicek),
  bukan sekadar percaya email yang dikirim aplikasi. Ini poin keamanan yang bagus untuk materi Security & Privacy.
