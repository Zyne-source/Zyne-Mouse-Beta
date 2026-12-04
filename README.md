# Zyne Mouse

App Android (Kotlin, Jetpack Compose) untuk memetakan mouse dan keyboard fisik ke game di HP. Tahap sekarang: **cangkang UI + irisan vertikal dengan data contoh**. Input ke game belum disuntikkan.

## Mendapatkan APK lewat GitHub

1. Buat repo baru di GitHub, lalu unggah seluruh isi folder ini (termasuk folder `.github`).
2. Buka tab **Actions**. Workflow **Build APK** jalan otomatis setiap push, atau jalankan manual lewat **Run workflow**.
3. Setelah hijau, buka run-nya, bagian **Artifacts**, unduh `zyne-mouse-debug-apk`. Di dalamnya ada `app-debug.apk`.
4. Pasang di HP (izinkan "pasang dari sumber lain"). Ini APK debug: bisa dipasang langsung, bukan untuk Play Store.

Kalau build gagal, buka log langkah **Build debug APK** dan kirim pesan error-nya. Kode ini belum pernah dikompilasi (pembuatnya tidak punya Android SDK), jadi error kecil di build pertama wajar.

## Yang sudah jalan

- Tiga tab (Main, Akun, Setelan) dengan transisi blur (Android 12 ke atas; di bawahnya fade biasa).
- Deteksi mouse dan keyboard fisik yang **sungguhan** (USB OTG atau Bluetooth).
- Detail game, geser-untuk-mulai (juga bisa Enter), pengaturan input, opsi tambahan, paket premium.

## Yang masih contoh

- Daftar game, kredit, premium, ID akun, dan status layanan adalah data lokal (`FakeZyneRepository`).
- Geser-untuk-mulai memotong 1 kredit tetapi belum menyuntikkan input atau membuka game.
- Pembayaran dan iklan belum tersambung. Tombol + dan "Ambil premium" hanya simulasi.

Rincian lengkap ada di `replica/build-log.md`.

## Struktur

- `app/` kode Android.
- `replica/` peta recon, arsitektur, skema database, token desain, matriks fitur.

## Sebelum rilis

Ganti ikon sementara (huruf Z), isi `Links.kt` dengan tautan komunitas sendiri, tentukan harga di `FakeZyneRepository`, dan cek nama "Zyne Mouse" di Play Store.
