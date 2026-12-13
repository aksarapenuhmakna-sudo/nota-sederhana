# Nota Sederhana (Android)

Aplikasi nota penjualan sederhana. Native Android (Kotlin), tanpa library tambahan, data tersimpan di HP.

## Fitur
- Master produk (nama, kode, harga, satuan, stok, opsi tanpa stok untuk jasa)
- Nota baru: data pembeli (nama, alamat, no HP), tambah barang, diskon per barang (Rp atau %), bayar, kembalian
- Stok berkurang otomatis saat nota disimpan, bertambah saat Barang Masuk dicatat, dikembalikan saat nota dihapus
- Cetak ke printer thermal Bluetooth 58/80 mm (ESC/POS), termasuk logo toko
- Header: logo, nama, alamat toko, data pembeli. Footer: teks bebas
- Riwayat nota, total hari ini dan bulan ini, stok menipis
- Laporan penjualan per bulan: nomor nota, tanggal, nama pembeli, jumlah transaksi, total penjualan, serta unduh XLS/PDF
- Saran otomatis nama, alamat, dan no HP pembeli saat membuat nota baru dari data nota sebelumnya
- Bagikan nota lewat teks atau WhatsApp, cadangan dan pemulihan data
- Halaman Atur: traktir kopi (QR), WhatsApp bantuan, versi aplikasi, periksa pembaruan

## Unggah ke GitHub
Repository tujuan: `https://github.com/aksarapenuhmakna-sudo/nota-sederhana` (harus **Public**, supaya aplikasi bisa memeriksa pembaruan tanpa token).
Jika nama repository berbeda, ubah `REPO` di `app/src/main/kotlin/com/notasederhana/app/Updater.kt`.

Lewat web: buat repository baru bernama `nota-sederhana`, lalu **Add file > Upload files** dan unggah seluruh isi folder ini (termasuk folder `.github` dan file `app/debug.keystore`).

Lewat terminal:

    git init -b main
    git add .
    git commit -m "Nota Sederhana"
    git remote add origin https://github.com/aksarapenuhmakna-sudo/nota-sederhana.git
    git push -u origin main

## Build dan rilis otomatis
Setiap push ke cabang `main`, GitHub Actions membangun APK dan membuat/memperbarui **Release** `v<versionName>` berisi `NotaSederhana.apk`.
Pasang pertama kali dari halaman Releases di HP: `https://github.com/aksarapenuhmakna-sudo/nota-sederhana/releases/latest`.

## Update otomatis di aplikasi
Aplikasi memeriksa rilis terbaru saat dibuka (maksimal tiap 12 jam) dan lewat tombol **Atur > Periksa pembaruan**.
Jika ada versi lebih baru, muncul dialog; tombol **Unduh** membuka file APK terbaru. Android tidak mengizinkan aplikasi biasa memasang dirinya sendiri secara diam-diam, jadi setelah terunduh, buka file-nya lalu pilih Pasang. Data tidak hilang karena APK memakai kunci tanda tangan yang sama.

Cara merilis versi baru:
1. Ubah `versionCode` (naik 1) dan `versionName` (mis. `1.3`) di `app/build.gradle.kts`.
2. Push ke `main`. Tunggu Actions selesai, rilis baru muncul otomatis.

## Tanda tangan (penting)
`app/debug.keystore` dipakai untuk semua build (di Android Studio maupun GitHub) supaya update bisa menimpa versi lama. Kunci ini bersifat umum seperti kunci debug Android, cukup untuk pemakaian pribadi. Jangan ganti file ini setelah aplikasi dipakai, karena HP akan menolak update dan data harus dihapus dulu.

## QR traktir kopi
QR tidak langsung tampil: di halaman Atur, ketuk kartu cangkir merah lalu QR muncul. Gambar QRIS ada di `app/src/main/res/drawable-nodpi/qr_traktir.png`. Untuk mengganti QR, timpa file itu dengan gambar baru bernama sama lalu build ulang.

## Ikon
Ikon menu bawah memakai Material Symbols (Apache License 2.0), lisensinya ada di `app/src/main/assets/licenses`.

## Font
Plus Jakarta Sans (tampilan aplikasi) dan JetBrains Mono (pratinjau nota), lisensi SIL Open Font License, berkas dan lisensinya ada di `app/src/main/assets/fonts`.

## Printer
Pasangkan printer lewat Pengaturan Bluetooth HP, lalu di aplikasi: Atur > Pilih printer > Cetak percobaan.
