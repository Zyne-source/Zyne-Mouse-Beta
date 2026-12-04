# Komponen Zyne Mouse

Dibaca dari `replica/recon.md` (S01-S08) dan `tokens.json`. Semua warna, radius, dan spasi memakai token, bukan nilai mentah. Aksesibilitas termasuk spesifikasi: sasaran sentuh minimal 48 dp, label untuk pembaca layar, fokus terlihat untuk keyboard dan mouse fisik (app ini dipakai dengan keyboard).

Aturan asli: bentuk dan pola dibangun ulang; logo, ikon, ilustrasi, teks, dan nama asli tidak dipakai. Ikon dari Material Symbols atau Lucide. Teks ditulis baru.

## Tombol
- Varian: primer (isi accent, teks on-accent), sekunder gelap (isi surface-inset, teks text), pil ikon (isi surface, ikon + label).
- Ukuran: tinggi 40-48 dp, radius 18 dp, label 12-13 sp / 600.
- State: default, pressed (naik terang 8%), focus-visible (cincin 2 dp accent), disabled (teks text-disabled), loading (label tetap ada untuk pembaca layar, tampil indikator kecil).
- Dipakai di: S04 "Beli sekarang", S07 "Reset Normal", S01 "Tambah Game".

## Pil status (Kredit, ID akun, Mouse, Keyboard)
- Pil Kredit: isi primary-container, teks "Kredit 84 / 100" (label 12 sp), tombol + bulat accent di kanan (sasaran sentuh 48 dp walau tampilan kecil).
- Pil ID: isi primary-container, teks monospasi pendek, salin saat ditekan lama.
- Pil perangkat: isi surface, ikon + teks "Tidak tersambung" (text-muted) atau "Tersambung" (status-ok).
- State: tersambung, tidak tersambung, sedang mencari. Deskripsi pembaca layar: "Mouse, tidak tersambung. Ketuk untuk menyambungkan."

## Kartu game (S01)
- Latar gambar buram dari ikon game, isi surface, radius 15 dp; ikon 65 dp di tengah, nama (title 15 sp), bilah bawah "Mulai Game".
- State: default, fokus, game tidak terpasang (abu, aksi "Pasang"), sedang berjalan.

## Bilah tab bawah (3 item)
- Tinggi 48 dp (asli lebih pendek), ikon + label (12 sp). Aktif: isi primary-container penuh, teks on-primary-container; tidak aktif: text-muted.
- Perpindahan: lihat bagian Transisi. Navigasi keyboard: panah kiri/kanan, Enter.

## Kartu bergrup + baris daftar (S05)
- Kartu: isi surface, radius 15 dp, padding 12 dp; judul grup caption 11 sp text-muted.
- Baris: tinggi 48 dp, label body 13 sp, chevron di kanan; nilai (mis. "System Default") text-muted sebelum chevron.
- State: default, pressed, fokus, disabled.

## Kartu pemantauan layanan (S05)
- Chip status "Tersambung" (dot hijau, status-ok-bg), angka uptime besar (display 23 sp, accent), tiga chip statistik PID / UID / VER (isi accent-container, label caption di atas nilai).
- State: tersambung, terputus (chip merah danger, tombol "Sambung ulang"), sedang menghubungkan.
- Uptime diperbarui tiap detik; pembaca layar hanya membaca saat fokus (bukan tiap detik).

## Dialog modal (S02, S06, S07)
- Isi surface, radius 20 dp, lebar sekitar 77% layar maksimal 620 dp, tanpa bayangan; latar diberi scrim + blur 12 dp.
- Tutup: tombol Kembali sistem, ketuk di luar, Esc dari keyboard. Fokus masuk ke elemen pertama saat dibuka.

## Segmented control (Mode Input, Hybrid, Home/Grafis)
- Dua opsi; terpilih isi accent teks on-accent; tidak terpilih isi surface-inset teks text-muted; terkunci menampilkan ikon gembok dan teks text-disabled.
- State terkunci: tekan membuka sheet "Fitur premium" (bukan mati diam). Deskripsi: "Virtual, terkunci, perlu premium."

## Slider berlabel
- Trek surface-inset, bagian aktif accent, gagang accent (22 dp), label nilai di kanan atas (caption accent). Nilai bisa negatif (-14).
- Sasaran sentuh gagang 48 dp; keyboard: panah mengubah 1, Page Up/Down mengubah 10. Mengumumkan nilai ke pembaca layar.

## Toggle
- Trek 46x26 dp; mati: abu gelap, hidup: accent. Label di kiri, keterangan 11 sp text-muted di bawah. Seluruh baris bisa disentuh.

## Slider geser-untuk-mulai (S02)
- Pil panjang berbingkai border, gagang accent berisi tiga panah; geser sampai ujung untuk memulai.
- Alternatif non-geser untuk aksesibilitas: ketuk dua kali pada gagang atau tombol "Mulai Game" tersembunyi untuk pembaca layar dan keyboard (Enter). State: siap, ditarik, memulai, gagal (kembali ke awal + pesan).

## Kartu harga (S04)
- Tiga kartu: tidak terpilih berbingkai border, terpilih bingkai text. Harga price 18 sp, keterangan caption ("~ Rp20.000 / bulan"), lencana "Hemat 50%" untuk tahunan (isi accent, teks on-accent).
- Radio semantik: satu terpilih; dibaca "1 Bulan, Rp25.000, dipilih".

## Daftar manfaat
- Ikon centang accent + teks body. Tidak ada state interaktif.

## Kartu info (LICENSE, DEVICE INFO)
- Judul label huruf kapital 11 sp berspasi huruf; baris pasangan label (text-muted) dan nilai (text) rata kanan.

## Transisi layar dengan blur (permintaan pengguna)
- Pindah tab: layar lama fade keluar + geser 24 px + blur 0 -> 16 dp; layar baru fade masuk + geser dari sisi berlawanan + blur 16 -> 0 dp. Durasi 320 ms, easing ease-out (0.2, 0, 0, 1).
- Buka dialog: latar blur 0 -> 12 dp; dialog fade + skala 0.96 -> 1 dalam 280 ms.
- Cara pasang: `AnimatedContent` dengan `screenEnter` / `screenExit` untuk gerak, dan animasikan radius blur lewat `animateDpAsState` pada konten: `Modifier.zyneBlur(radius)` (lihat `ZyneTheme.kt`).
- Cadangan: di bawah Android 12 `zyneBlur` tidak melakukan apa-apa (hanya fade + geser). Kalau "Hapus animasi" aktif: fade 80 ms, tanpa geser dan tanpa blur.
- Performa: blur seluruh layar mahal di perangkat murah. Batasi blur ke konten yang bertransisi, jangan blur saat game sedang berjalan, dan uji di perangkat kelas menengah.

## Yang belum ada karena layarnya belum terlihat
Tambah Game (S03), isi kredit / iklan (S09), daftar Bahasa (S08), onboarding izin (S10), layar sambung perangkat. Komponennya akan memakai pola di atas (daftar baris, kartu, dialog); spesifikasinya ditambah setelah ada screenshot.
