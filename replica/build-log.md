# Build log

Tanggal build: 2026-12-04. Tidak ada Android SDK atau emulator di lingkungan pembuat, jadi **kode belum dikompilasi dan belum dijalankan**. Tidak ada screenshot hasil (`replica/clone-screens/` kosong); langkah itu perlu dilakukan di perangkat.

| ID | layar | status | yang belum ada / catatan |
| --- | --- | --- | --- |
| S01 | Main (beranda) | selesai (data contoh) | "Daftarkan game" menambah game contoh, belum membaca app terpasang; ikon game pengganti huruf pertama; status mouse/keyboard nyata |
| S02 | Detail game, tab Utama | selesai | geser-untuk-mulai memotong 1 kredit tapi belum membuka game atau menyuntik input |
| S02b | Detail game, tab Grafis | sebagian | UI dan penyimpanan saja; belum diterapkan ke game (cara kerja belum diputuskan, lihat recon) |
| S03 | Tambah game | belum | screenshot asli belum ada |
| S04 | Akun | selesai (premium contoh) | pembelian Google Play belum ada; harga sementara |
| S05 | Setelan | selesai | PID/UID adalah proses app, bukan helper shell; tautan komunitas kosong; bahasa baru berupa toast |
| S06 | Opsi tambahan | sebagian | toggle tersimpan, belum mengubah opsi pengembang Android |
| S07 | Pengaturan input | sebagian | gerbang premium bekerja; mode/prioritas belum berefek ke input |
| S08 | Bahasa | belum | daftar bahasa belum dilihat |
| S09 | Kredit / iklan | sebagian | tombol + memberi 10 kredit contoh; AdMob belum ada |
| S10 | Izin awal (onboarding) | belum | perlu helper input dan screenshot |

## Lebih sulit dari perkiraan / keputusan

- **Mesin input (helper berhak shell, overlay, keymap) tidak dibangun.** Itu bagian tersulit dan tidak bisa diuji tanpa perangkat. Tonggak berikutnya, bukan sisa kecil.
- **Font:** Chakra Petch dan Inter belum disertakan (tidak ada akses unduh). Memakai font sistem. Letakkan TTF di `res/font` dan atur di `ZyneType` untuk memakainya.
- **Panah kiri/kanan antar tab** belum ada; navigasi keyboard memakai Tab dan Enter (cincin fokus sudah ada).
- **Teks** masih tertanam di kode (bukan `strings.xml`); pindahkan saat memasang pilihan bahasa.
- **Tes otomatis** belum ada.

## Aturan kredit (sama dengan rencana server)

1 kredit = 1 peluncuran, dipotong saat mulai, tidak dikembalikan. Diperiksa dulu sebelum dipotong: layanan berjalan, ada mouse atau keyboard terhubung, kredit cukup (premium gratis). Saat server ada, ganti `FakeZyneRepository` dengan implementasi Supabase di balik antarmuka `ZyneRepository`; layar tidak berubah.

## Mesin input (Shizuku)
- 2026-12-05: selesai dikompilasi (CI hijau). Belum diuji di perangkat: Shizuku UserService, injeksi MotionEvent lewat refleksi InputManager, pointer capture pada overlay. Posisi bawaan Free Fire hanya perkiraan; atur lewat editor tata letak.
- Risiko diketahui: game bisa menganggap hilang fokus saat overlay fokus; API tersembunyi bisa berubah di Android 16.
