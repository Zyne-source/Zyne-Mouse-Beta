# Recon map v2: app "Nebula" (By Henpeex), key mapper mouse + keyboard untuk game Android

Platform: Android. Cakupan: UI APK itu sendiri (beranda, detail game, akun, pengaturan). UI di dalam game (overlay, editor keymap saat bermain) di luar cakupan, sesuai arahan pengguna. Untuk: produk milik sendiri, wajib rebrand.
Bukti: 7 screenshot akun milik pengguna (Android 16) + sumber publik GG Mouse Pro. Layar yang belum dikirim ditandai "belum dilihat".

## Sumber

| sumber | isi | URL |
| --- | --- | --- |
| Screenshot akun pengguna | beranda, detail game, Akun Saya, Pengaturan + 2 dialog | dikirim di chat |
| SourceForge, GG Mouse Pro | mouse+keyboard fisik ke game HP | https://sourceforge.net/app/gg-mouse-pro/android/ |
| mwm.ai, GG Mouse Pro (iOS) | planner keybind, konverter sensitivitas, panduan DPI, 12 profil game | https://mwm.ai/apps/gg-mouse-pro/6771162376 |
| BlueStacks, GG Mouse Pro 2 | konverter keyboard+mouse, makro, layout kustom | https://www.bluestacks.com/apps/tools/gg-mouse-pro-on-pc.html |

## Layar (S): hanya UI APK

| ID | layar | cara ke sana | tujuan | komponen kunci | state terlihat |
| --- | --- | --- | --- | --- | --- |
| S01 | Mulai Game (beranda) | tab "Mulai Game" | daftar game dan status perangkat | header, pil Kredit 84/100 dengan +, pil ID akun, "Tambah Game", pil status mouse, pil status keyboard, kartu game | 1 game; mouse dan keyboard "Tidak tersambung" |
| S02 | Detail game (dialog) | ketuk kartu game | atur dan mulai satu game | ikon, package name (com.dts.freefireth), nama, segmented "Home / Grafis", slider geser-untuk-mulai (tiga panah hijau) | tab Home terpilih; isi bawah terpotong; tab Grafis belum dilihat |
| S02b | Detail game, tab Grafis | S02 > "Grafis" | ubah tampilan grafis game | gambar pratinjau ikon dengan keterangan "Normal · Normal · Tajam", slider Texture Filtering (nilai "Normal"), slider Resolusi Filtering (nilai "Normal"), toggle Piksel Tajam (aktif; keterangan: tekstur tanpa penghalusan), tombol "Reset Normal" (tertutup sebagian) | Piksel Tajam aktif, dua slider di posisi awal |
| S11 | Panel menu dalam game (referensi saja) | geser dari kiri saat game berjalan | pintasan saat bermain | header "Nebula Mouse Pro", kisi 2 kolom ubin (ikon + label), bisa digulir, gagang putih di tepi: Edit keymap, Profil Keymap (sub-label nama profil), Pengaturan Mouse, Macro (terkunci), Pengaturan keymap, Skala Resolusi, Crosshair Assist, Monitoring Info, Pembersih Ram, Tampilkan Koordinat (tag OFF), Kembali ke Aplikasi, Matikan Aplikasi | di luar cakupan sesuai arahan; dicatat sebagai referensi |
| S03 | Tambah Game | tombol "Tambah Game" | daftarkan app terpasang | belum dilihat | belum dilihat |
| S04 | Akun Saya | tab "Akun Saya" | profil, lisensi, info perangkat, beli premium | avatar, "user-e9a465c0", paket "Nebula Free", kartu LICENSE, kartu DEVICE INFO (Model, Android+API, ABI), 3 kartu paket, daftar manfaat, tombol "Beli sekarang" | akun gratis; paket 1 Bulan terpilih |
| S05 | Pengaturan | tab "Pengaturan" | status layanan dan setelan | kartu "Pemantauan Layanan" (status Tersambung, uptime hitung berjalan, chip PID/UID/VER), grup "Setelan dasar" (Pengaturan Tambahan, Pengaturan Input, Bahasa), grup "Dukung Kami" (Saluran WhatsApp, Server Discord, TikTok Resmi) | layanan tersambung |
| S06 | Pengaturan Tambahan (dialog) | S05 > Pengaturan Tambahan | pintasan opsi pengembang Android | 2 toggle: Tampilkan koordinat sentuhan, Tampilkan sentuhan; teks bantuan hijau | keduanya mati |
| S07 | Pengaturan Input (dialog) | S05 > Pengaturan Input | mode dan prioritas input | pilihan Mode Input (Kompatibilitas terpilih, Virtual terkunci), pilihan Input Hybrid (Aktif terkunci, Mati terpilih), slider Prioritas Input (nilai -14), tombol "Reset Normal" | Virtual dan Hybrid Aktif terkunci (premium) |
| S08 | Bahasa | S05 > Bahasa | pilih bahasa | baris bernilai "System Default" | daftar belum dilihat |
| S09 | Kredit / iklan | tombol + di pil Kredit | tambah kredit | belum dilihat | belum dilihat |
| S10 | Izin awal (onboarding) | pertama kali | siapkan layanan | belum dilihat | belum dilihat (inferensi) |

## Alur (F)

- F01 Main game: S01 ketuk kartu -> S02 -> geser untuk mulai. Klik jalur utama: 2 (ketuk + geser). Edge: perangkat belum tersambung, layanan mati, kredit 0.
- F02 Sambung perangkat: S01 ketuk pil mouse/keyboard (layar sambung belum dilihat).
- F03 Beli premium: S04 pilih paket -> "Beli sekarang" -> pembayaran (belum dilihat).
- F04 Atur input: S05 > S07, ubah mode/prioritas, "Reset Normal". Edge: pilihan terkunci untuk akun gratis (tampil ikon gembok).
- F05 Cek layanan: S05 baca status, uptime, PID/UID/VER.
- F06 Ubah bahasa: S05 > S08.
- F07 Buka komunitas: S05 > WhatsApp / Discord / TikTok (tautan keluar).
- F08 Tambah kredit: S01 ketuk + -> S09 (belum dilihat).

## Komponen

Header (logo, "By ..."), pil (Kredit dengan tombol +, ID akun, status), tombol pil dengan ikon, kartu game (ikon, nama, tombol bawah), bilah tab bawah 3 item (aktif = blok hijau penuh), kartu bergrup dengan judul kecil abu, baris daftar dengan chevron dan nilai di kanan, chip status berdot hijau, kartu angka besar (uptime) dengan tiga chip statistik (label + nilai), dialog modal tengah, segmented control 2 opsi (terpilih = hijau mint, terkunci = gembok), slider dengan label nilai, toggle, tombol penuh gelap ("Reset Normal", "Beli sekarang"), kartu harga bertiga (terpilih = bingkai terang), lencana ("Hemat 50%"), daftar centang manfaat, slider geser-untuk-mulai, kartu info (LICENSE, DEVICE INFO) dengan label huruf kapital kecil. Tema gelap, aksen hijau mint dan teal. Landscape.

## Model data (inferensi)

- User: short_id (8 hex), plan (free|premium), premium_until, kredit (84/100). Bukti: S01, S04. Tinggi.
- Game: package_name, nama, ikon, pengaturan per game (Home, Grafis). Bukti: S02. Sedang.
- Subscription: paket 1/3/12 bulan, harga, masa berlaku. Bukti: S04. Tinggi.
- InputSettings: mode (kompatibilitas|virtual), hybrid (bool), prioritas (int, bisa negatif), tampil koordinat, tampil sentuhan, bahasa. Bukti: S06, S07, S08. Tinggi.
- ServiceStatus (lokal): connected, started_at, pid, uid, version. Bukti: S05. Tinggi.
- DeviceInfo (lokal): model, versi Android + API, ABI. Bukti: S04. Tinggi.
- CreditLedger: tebakan; mekanisme iklan belum terlihat.

## Temuan penting dari screenshot baru

- **Layanan berjalan dengan UID 2000 (pengguna shell Android), bukan layanan aksesibilitas.** Kartu "Pemantauan Layanan" menampilkan PID, UID 2000, VER 0.1, dan uptime beberapa hari. Artinya app memakai proses helper berhak shell (cara umum: Wireless Debugging atau Shizuku), bukan AccessibilityService. Ini mengubah pendekatan injeksi di `architecture.md`.
- Fitur premium nyata: Tanpa iklan, kredit tanpa batas, Macro block, Input mode virtual dan hybird, Interval dan Duration Tap 1 ms.
- Harga paket (IDR): 1 Bulan Rp25.000; 3 Bulan Rp60.000 (sekitar Rp20.000 per bulan); 1 Tahun Rp120.000 (sekitar Rp10.000 per bulan, "Hemat 50%"). Harga clone ditentukan sendiri.
- Gembok pada Virtual dan Hybrid Aktif: fitur digerbangkan lisensi dari server.

## Catatan dari screenshot terbaru

- Tab Grafis (S02b) mengubah filter tekstur dan resolusi untuk game. Cara kerjanya belum jelas (pengaturan app atau mengubah berkas konfigurasi game). Kalau mengubah berkas game atau membuat tampilan game lebih mudah dibaca dari lawan, itu bisa melanggar syarat layanan game. Putuskan itu sebelum dibangun.
- Panel dalam game memuat "Crosshair Assist" (penanda bidik di layar). Alat bantu bidik di game menembak biasanya dianggap tidak adil dan bisa memicu sanksi akun. Saya tandai `skip` di matriks fitur; yang lain di panel itu (keymap, profil, mouse, resolusi, monitoring, pembersih RAM) tidak bermasalah.
- Ada pembersih RAM, monitoring info, dan skala resolusi di panel itu: fitur utilitas biasa.

## Keputusan produk (dari pengguna)

- **Nama clone: Zyne Mouse.** Dipakai di semua teks, ikon, dan paket (mis. "Zyne Free", "Zyne Premium"). Nama dan logo asli tidak dipakai. Logo baru perlu dibuat sendiri; sebelum rilis cek merek dan nama paket di Play Store.
- **Transisi antar layar dibuat halus dengan efek blur.** Setiap pindah layar (tab bawah, buka dialog, kembali) memakai animasi: layar lama memudar dan mengabur, layar baru muncul dari kabur menjadi tajam. Spesifikasi awal:
  - durasi 280-350 ms, kurva ease-out; tab bawah: geser horizontal ringan 24 dp + fade;
  - blur 0 -> 16 dp -> 0 (Jetpack Compose `Modifier.blur`, Android 12+/API 31 ke atas);
  - dialog: latar di belakang mengabur sekitar 12 dp, dialog masuk dengan fade + skala 0.96 -> 1;
  - Android 11 ke bawah dan perangkat lemah: tanpa blur, hanya fade + skala;
  - hormati pengaturan "Hapus animasi" Android: tanpa gerak dan tanpa blur.

## Tidak disalin

Nama "Nebula" dan "Henpeex", logo (planet spiral hijau), semua teks dan terjemahan, ikon dan latar game (milik Garena), dan tautan WhatsApp, Discord, TikTok milik mereka.

## Risiko

- Helper berhak shell butuh pairing Wireless Debugging (Android 11+) atau Shizuku; berhenti saat reboot atau saat Wi-Fi putus. Onboarding ini bagian tersulit untuk pengguna awam.
- Syarat layanan game dapat melarang alat input otomatis; akun pemain bisa terkena sanksi. Hanya bangun pemetaan input biasa, tanpa bantuan bidik atau bypass anti-cheat.
- Distribusi di Google Play sulit untuk app yang meminta helper shell; siapkan jalur APK langsung.

## Ukuran

Layar APK: 10 (7 terlihat, 3 belum). Alur: 8. Entitas: 7. Bagian tersulit: (1) helper berhak shell dan pairing, (2) lisensi premium dan pembayaran, (3) latensi input. Ukuran UI APK saja: M (beberapa minggu); dengan mesin input: L.

Berikutnya: `/replica-design`, karena sekarang ada cukup layar untuk mengukur token. Lebih baik dulu kirim S03 (Tambah Game), S09 (Kredit/iklan), S08 (Bahasa), dan tab Grafis.
