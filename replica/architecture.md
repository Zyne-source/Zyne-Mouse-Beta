# Arsitektur: app key mapper Android (kredit dari iklan atau VIP)

Dibaca dari: `replica/recon.md`, `replica/features.csv`. Jawaban pengguna: platform Android; kredit didapat dari iklan atau beli VIP (kredit tanpa batas).

Aturan kredit: 1 kredit = 1 game yang dimainkan. Dipotong satu kali saat sesi dimulai (tombol "Mulai Game"), berapa pun lama bermain. Batas saldo 100 (sesuai pil "84 / 100"). Jumlah kredit per game, per iklan, dan batasnya ada di tabel `app_config`, jadi bisa diubah tanpa rilis app. VIP: tidak ada pemotongan.

Dikonfirmasi pengguna: "1 game" = satu kali Mulai Game (satu peluncuran), bukan satu pertandingan di dalam game. Kredit tidak dikembalikan, bahkan kalau game gagal terbuka.

## Stack

| layer | pilihan | alasan |
| --- | --- | --- |
| klien | Kotlin + Jetpack Compose | injeksi input, overlay, dan USB/Bluetooth HID hanya benar-benar bisa native; Expo tidak cukup |
| injeksi input | helper berhak shell (UID 2000), dijalankan lewat Wireless Debugging atau Shizuku; AccessibilityService hanya cadangan | bukti dari recon v2: kartu "Pemantauan Layanan" menunjukkan UID 2000. Klien bicara ke helper lewat socket lokal |
| overlay | `SYSTEM_ALERT_WINDOW` (TYPE_APPLICATION_OVERLAY) | tombol dan kursor mengambang di atas game |
| perangkat | `InputDevice` + `MotionEvent`/`KeyEvent`, Bluetooth HID, USB OTG | baca mouse dan keyboard fisik |
| penyimpanan lokal | Room (SQLite) | keymap tetap jalan offline |
| backend | Supabase (Postgres + Auth + Edge Functions) | terkelola, murah di nol pengguna; satu database |
| auth | Supabase Auth: anonim (ID perangkat) lalu tautkan Google | ID pendek seperti `e9a465c0` cocok dengan akun anonim |
| iklan | AdMob rewarded + server-side verification (SSV) | kredit hanya diberi server setelah callback sah |
| VIP | Google Play Billing (langganan) + verifikasi Play Developer API + RTDN | pembayaran di Play wajib untuk app digital |
| job | pg_cron / Supabase scheduled functions | bersihkan sesi menggantung, reset kuota harian |
| hosting | Supabase (managed) | tidak ada server sendiri |

Prinsip: saldo kredit otoritatif di server. Klien tidak pernah menulis saldo; hanya meminta server memberi atau memotong.

## Skema

Lihat `replica/schema.sql`. Ringkasan (7 tabel):

- `profiles`: akun (short_id 8 hex, is_vip, vip_until)
- `app_config`: kunci/nilai (kredit per game, batas saldo, kredit per iklan, batas iklan per hari)
- `credit_ledger`: buku besar (delta, alasan, kunci idempotensi); sumber kebenaran saldo
- `credit_balances`: saldo cache, diperbarui oleh trigger
- `ad_rewards`: satu baris per transaksi iklan terverifikasi (transaction_id unik)
- `subscriptions`: status VIP dari Play (purchase_token unik)
- `keymap_profiles`: profil keymap per game, disimpan sebagai jsonb, untuk sinkron antar perangkat
- `play_sessions`: sesi bermain (mulai, heartbeat, selesai, kredit terpakai)

Aturan akses: Row Level Security. Pengguna hanya bisa SELECT miliknya sendiri di semua tabel dan INSERT/UPDATE/DELETE di `keymap_profiles` saja. Tulis ke `credit_ledger`, `ad_rewards`, `subscriptions`, `play_sessions` hanya lewat Edge Function (service role).

Batasan keras dari recon:
- Dua callback iklan yang sama tidak boleh memberi kredit dua kali: `unique(transaction_id)` di `ad_rewards` dan `unique(user_id, idempotency_key)` di ledger.
- Saldo tidak boleh negatif atau melewati batas: `check` di `credit_balances`.
- Satu pengguna maksimal satu sesi aktif: unique partial index pada `play_sessions` (status = 'active').

## API

| method path | fungsi | siapa | input | output | alur |
| --- | --- | --- | --- | --- | --- |
| POST /auth/anonymous | buat akun anonim | publik | device_id | session, short_id | F05 |
| POST /auth/link-google | tautkan akun | login | id_token | profil | F05 |
| GET /me | profil, saldo, status VIP | login | | profil + saldo | S01 S07 |
| GET /keymaps?package= | ambil profil keymap | login | package_name | daftar profil | F04 |
| PUT /keymaps/:id | simpan keymap | login | bindings, sensitivitas | profil | F04 |
| DELETE /keymaps/:id | hapus keymap | login | | ok | F04 |
| POST /sessions/start | cek kredit, potong 1 kredit (VIP: gratis), buka sesi | login | package_name | session_id, saldo | F01 |
| POST /sessions/:id/heartbeat | tandai sesi masih hidup (tanpa potong kredit) | login | | ok | F01 |
| POST /sessions/:id/end | tutup sesi | login | | ringkasan | F01 |
| GET /ads/ssv (webhook masuk) | callback AdMob, beri kredit | AdMob (tanda tangan diverifikasi) | transaction_id, user_id, signature | 200 | F03 |
| POST /billing/verify | verifikasi pembelian VIP | login | purchase_token, product_id | status VIP | F03 |
| POST /billing/rtdn (webhook masuk) | pembaruan langganan dari Google | Google Pub/Sub | notifikasi | 200 | F03 |
| GET /config | biaya, batas, harga tampil | publik | | app_config publik | S06 |

Pemotongan 1 kredit memakai kunci idempotensi = session_id, jadi permintaan `start` yang terkirim dua kali tidak memotong dua kali. Tidak ada pengembalian kredit (keputusan pengguna). Karena itu klien sebaiknya memastikan game benar-benar bisa dibuka (app terpasang, izin aktif, perangkat tersambung) sebelum memanggil `/sessions/start`, supaya kredit tidak terpotong untuk peluncuran yang pasti gagal.

Job terjadwal: tiap menit tutup sesi tanpa heartbeat > 2 menit; tiap hari 00:00 UTC reset hitungan iklan harian; tiap jam sinkronkan langganan yang kedaluwarsa.

## Bagian yang berisiko

- **Helper berhak shell.** Perlu pairing Wireless Debugging (Android 11+) atau Shizuku, berhenti saat reboot, dan sulit bagi pengguna awam; onboarding (S10) harus sangat jelas. Kebijakan Google Play bisa menolak app seperti ini, jadi siapkan distribusi APK langsung. Kalau helper dipakai, AccessibilityService tetap jadi cadangan.
- **Gerbang premium.** Mode Virtual, Input Hybrid Aktif, Macro block, dan interval tap 1 ms terkunci untuk akun gratis; cek `profiles.is_vip` di server dan simpan hasilnya terenkripsi di klien.
- **Latensi injeksi.** `dispatchGesture` bisa lambat untuk gerak kamera berkelanjutan. Uji di perangkat kelas menengah sejak irisan pertama; anggarkan waktu.
- **Anti-penyalahgunaan kredit.** Klien tidak dipercaya: saldo dan pemotongan di server, SSV untuk iklan, batas iklan per hari, satu sesi aktif per akun. Akun anonim mudah dibuat ulang, jadi ikat batas ke ID perangkat dan Play Integrity API.
- **Aturan game.** Alat input bisa melanggar syarat layanan game. Bangun hanya pemetaan input biasa; tidak ada bantuan bidik atau bypass anti-cheat.
- **Overlay dan izin.** Dua izin sensitif (aksesibilitas dan overlay) perlu onboarding jelas (S09), dan Android 13+ membatasi izin aksesibilitas untuk app dari luar toko.
- **Idempotensi.** Callback iklan dan RTDN bisa datang dua kali; pakai kunci idempotensi di setiap pemberian kredit.
- **Zona waktu.** Semua waktu `timestamptz` UTC; reset harian pakai UTC, tampilkan di zona pengguna.
- **Penghapusan data.** Sediakan hapus akun (ledger dan keymap ikut terhapus) untuk kepatuhan.

## Urutan build

1. **Irisan vertikal (S01, S04, S05).** Beranda dengan satu game, sambung mouse atau keyboard, satu keymap tetap (hardcode) yang menyuntik tap lewat aksesibilitas, overlay minimal. Tanpa akun dan tanpa kredit. Membuktikan bagian tersulit.
2. **Must-have.** Tambah game (S02), editor keymap (S03) + Room, izin dan onboarding (S09), akun anonim (S07), sesi + kredit di server (`credit_ledger`, `/sessions/*`; potong 1 kredit saat start).
3. **Should-have.** Iklan rewarded + SSV (S06), VIP lewat Play Billing, profil keymap tersinkron, pengaturan sensitivitas (S08), indikator status perangkat.
4. **Could-have.** Konverter sensitivitas, kalkulator DPI, makro, profil game siap pakai.
5. **Perbaikan** dari `/replica-entrepreneur`, setelah dijalankan.

Setiap tonggak memuat: layar (S-ID), tabel, rute. Tonggak 1 tidak butuh backend sama sekali.

## Mapping ke matriks fitur

Semua baris `must` ada di tonggak 1-2; `should` di tonggak 3; `could` di tonggak 4. Baris `skip` (bantuan bidik/bypass anti-cheat, logo dan teks asli) tidak dibangun.

Berikutnya: `/replica-design`.
