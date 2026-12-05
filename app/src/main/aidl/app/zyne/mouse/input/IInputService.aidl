package app.zyne.mouse.input;

// Dijalankan di proses berhak shell lewat Shizuku. Semua panggilan sentuhan bersifat oneway agar tidak memblokir.
interface IInputService {
    // Kode transaksi 16777114 wajib untuk destroy() menurut Shizuku.
    void destroy() = 16777114;

    // action: 0 = turun, 1 = angkat, 2 = geser. pointerId 0..9. x dan y dalam piksel layar.
    // Kosong kalau helper siap, selain itu alasan kegagalan.
    String diag() = 2;

    oneway void touch(int action, int pointerId, float x, float y) = 1;
}
