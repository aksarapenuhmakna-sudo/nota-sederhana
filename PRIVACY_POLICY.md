# Kebijakan Privasi — Nota Sederhana

Terakhir diperbarui: 18 Desember 2026

**Nota Sederhana** (`com.notasederhana.app`) adalah aplikasi kasir dan pencatatan nota penjualan offline untuk perangkat Android. Privasi pengguna adalah prioritas kami.

## 1. Pengumpulan dan Penyimpanan Data
- **Aplikasi tidak mengumpulkan, mengirim, atau menjual data pribadi Anda ke server pengembang maupun pihak ketiga.**
- Seluruh data yang Anda masukkan ke dalam aplikasi—seperti daftar produk, stok, harga, riwayat nota penjualan, data pembeli (nama, alamat, nomor HP), nama/alamat/nomor telepon toko, serta logo toko—**disimpan secara lokal di penyimpanan internal perangkat Anda** menggunakan database SQLite dan preferensi lokal aplikasi.
- Aplikasi tidak menggunakan SDK analitik, pelacakan iklan (*advertising ID*), atau layanan *cloud* pihak ketiga.

## 2. Penggunaan Izin Perangkat
Aplikasi hanya meminta izin yang diperlukan agar fitur kasir berjalan dengan baik:
- **Bluetooth (`BLUETOOTH`, `BLUETOOTH_ADMIN`, `BLUETOOTH_CONNECT`)**: Digunakan hanya untuk mencari, menghubungkan, dan mengirim perintah cetak struk ke printer thermal Bluetooth milik Anda.
- **Internet (`INTERNET`)**: Pada versi Google Play, aplikasi tidak melakukan pemeriksaan pembaruan ke GitHub (pembaruan dikelola melalui Google Play Store). Izin jaringan bawaan tidak digunakan untuk mengumpulkan data atau menampilkan iklan.

## 3. Berbagi Data, Ekspor, dan Cadangan
- **Berbagi Nota (Teks / Gambar / WhatsApp)**: Aplikasi hanya membuat ringkasan teks atau gambar nota di perangkat Anda ketika Anda menekan tombol bagikan, lalu menyerahkannya ke aplikasi pihak ketiga (seperti WhatsApp) yang Anda pilih sendiri melalui menu sistem Android.
- **Ekspor Laporan (`.xls` / `.pdf`) & Cadangan Database (`.db`)**: File laporan dan cadangan hanya disimpan ke folder atau lokasi yang Anda pilih secara eksplisit melalui sistem pemilihan file Android (*Storage Access Framework*).

## 4. Keamanan dan Penghapusan Data
- Karena data tersimpan sepenuhnya di perangkat Anda, Anda memiliki kendali penuh atas data tersebut.
- Anda dapat menghapus produk, nota, atau mengganti data melalui aplikasi, memulihkan dari cadangan lokal, atau menghapus seluruh data aplikasi kapan saja melalui **Pengaturan Android > Aplikasi > Nota Sederhana > Hapus data** atau dengan mencopot pemasangan (*uninstall*) aplikasi.

## 5. Perubahan Kebijakan Privasi
Jika ada pembaruan pada kebijakan privasi ini di masa mendatang, versi terbaru akan diperbarui pada halaman ini disertai tanggal pembaruan terbaru.

## 6. Kontak
Jika Anda memiliki pertanyaan terkait kebijakan privasi atau penggunaan aplikasi Nota Sederhana, silakan hubungi pengembang melalui WhatsApp: **+62817301113** atau melalui repositori resmi: https://github.com/aksarapenuhmakna-sudo/nota-sederhana.
