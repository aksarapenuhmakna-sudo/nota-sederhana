# Aset & Panduan Rilis Google Play — Nota Sederhana

## 1. Informasi Aplikasi
- **Package Name**: `com.notasederhana.app`
- **Version Name**: `1.9`
- **Version Code**: `10`
- **Min / Target SDK**: `24` / `36`

---

## 2. Teks Store Listing (Bahasa Indonesia)

### Nama Aplikasi (maks. 30 karakter)
```text
Nota Sederhana
```

### Deskripsi Singkat (maks. 80 karakter — 77 karakter)
```text
Catat penjualan, kelola stok, cetak nota Bluetooth & laporan PDF/XLS offline.
```

### Deskripsi Lengkap (maks. 4000 karakter)
```text
Nota Sederhana adalah aplikasi pencatatan nota penjualan dan stok barang yang ringan, cepat, dan bekerja penuh secara offline di HP Anda — tanpa perlu login, tanpa biaya langganan, dan tanpa koneksi internet.

Cocok untuk toko kelontong, warung, UMKM, konter, bengkel, jasa, hingga pedagang harian yang membutuhkan nota rapi dalam hitungan detik.

FITUR UTAMA:
• Buat Nota Cepat
  Tambah barang ke keranjang, atur jumlah, hitung total, uang diterima, serta kembalian atau kurang bayar secara otomatis.
• Diskon Per Barang (Rp atau %)
  Beri potongan harga langsung dalam rupiah atau persentase untuk setiap item di nota.
• Saran Otomatis Data Pembeli
  Saat mengetik nama, alamat, atau nomor HP pembeli di nota baru, aplikasi menyarankan data dari riwayat transaksi sebelumnya agar input lebih cepat.
• Kelola Produk & Stok Otomatis
  Atur nama, kode/barcode, harga jual, satuan, dan stok barang. Tersedia opsi produk tanpa stok untuk layanan atau jasa. Stok otomatis berkurang saat nota disimpan, bertambah saat Barang Masuk dicatat, dan kembali jika nota dihapus.
• Cetak ke Printer Thermal Bluetooth
  Mendukung printer thermal Bluetooth 58 mm dan 80 mm (ESC/POS), lengkap dengan logo toko, header nama/alamat/telepon toko, data pembeli, serta footer custom.
• Bagikan Nota Instan
  Kirim nota dalam format teks atau gambar langsung ke WhatsApp pembeli maupun aplikasi lain.
• Laporan Penjualan Bulanan & Ekspor XLS/PDF
  Pantau ringkasan penjualan hari ini, bulan ini, daftar stok menipis, serta rekap transaksi bulanan yang dapat diekspor ke file Excel (.xls) dan PDF (.pdf).
• Cadangkan & Pulihkan Data
  Simpan cadangan database (.db) ke penyimpanan HP atau Google Drive Anda dan pulihkan kapan saja.

Semua data tersimpan aman di perangkat Anda sendiri.
```

### Catatan Rilis (Release Notes v1.9)
```text
• Saran otomatis nama, alamat, dan nomor HP pembeli saat membuat nota baru dari riwayat sebelumnya.
• Dukungan tampilan layar penuh (edge-to-edge) untuk Android 15 dan 16.
• Peningkatan kestabilan dan penyesuaian build khusus Google Play.
```

---

## 3. Jawaban Formulir Google Play Console

### Kebijakan Privasi (Privacy Policy URL)
Setelah push ke GitHub, gunakan URL publik berikut:
```text
https://github.com/aksarapenuhmakna-sudo/nota-sederhana/blob/main/PRIVACY_POLICY.md
```
*(Atau aktifkan GitHub Pages bila ingin versi HTML).*

### Data Safety (Keamanan Data)
- **Does your app collect or share any of the required user data types?** -> **No** (Tidak mengumpulkan dan tidak membagikan data pengguna ke server mana pun; seluruh data tersimpan lokal di perangkat).

### Iklan & Akses Aplikasi
- **Ads**: **No, my app does not contain ads**.
- **App access**: **All functionality is available without special access** (tidak ada login/akun).
- **Target audience**: Umum / Bisnis (18+ atau semua usia non-anak; pastikan tidak menargetkan anak-anak agar tidak terkena kebijakan Families).

### Aset Grafis di Folder Ini
- `play-store/icon-512.png` — Ikon Play Store (`512 × 512 px`)
- `play-store/feature-graphic-1024x500.png` — Feature Graphic (`1024 × 500 px`)
- **Screenshot HP**: Ambil minimal 2–4 tangkapan layar dari emulator atau HP (mis. Beranda, Nota Baru, Pratinjau Nota, Laporan Bulanan).

---

## 4. Checklist GitHub Desktop & GitHub Actions (`.github/workflows/play-store.yml`)

### Langkah Push lewat GitHub Desktop
1. Buka repository `nota-sederhana` di **GitHub Desktop**.
2. Pastikan hanya file kode, `.gitignore`, `PRIVACY_POLICY.md`, `play-store/*`, dan `.github/workflows/play-store.yml` yang terpilih (jangan pernah commit file `.jks`, `.keystore`, atau JSON service account).
3. Isi ringkasan commit, misalnya: `v1.9: siapkan rilis Google Play (targetSdk 36, workflow, privacy policy, aset)` lalu klik **Commit to main** -> **Push origin**.

### GitHub Secrets yang Wajib Diisi untuk Workflow `Publish to Google Play`
Masuk ke repository GitHub -> **Settings > Secrets and variables > Actions > New repository secret**, lalu tambahkan 5 secret berikut:
1. `KEYSTORE_BASE64` — isi base64 dari file release keystore (`.jks`) Anda.
2. `KEYSTORE_PASSWORD` — password keystore.
3. `KEY_ALIAS` — alias key di dalam keystore.
4. `KEY_PASSWORD` — password key alias.
5. `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` — isi lengkap file JSON Service Account Google Cloud yang sudah diberi akses rilis di Google Play Console.

### Menjalankan Rilis ke Google Play
- Untuk rilis pertama kali ke Google Play Console, biasanya AAB pertama perlu diunggah **sekali secara manual** di **Internal testing** agar aplikasi terdaftar di Play Console (file lokal sudah ada di `app/build/outputs/bundle/release/app-release.aab` — pastikan menandatanganinya dengan keystore release sebelum upload manual, atau jalankan workflow setelah secret terisi).
- Untuk rilis otomatis lewat GitHub Actions: buka tab **Actions > Publish to Google Play > Run workflow** (pilih track `internal` dan status `draft` sampai lolos review pertama), atau push tag `play-v1.9`.
