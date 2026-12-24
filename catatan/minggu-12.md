# Catatan Minggu 12: REST API Dasar dengan Spring Boot

## Yang saya kerjakan
Pada Minggu 12, saya mengimplementasikan lapisan REST API dasar di modul `api/` dengan memisahkan `AsetController` (hanya menangani HTTP request/response), `AsetService` (logika aplikasi dan pemanggilan `AsetFactory` dari modul `core`), serta penanganan `AsetTidakDitemukanException` -> HTTP `404` pada `GlobalExceptionHandler`. Penyimpanan tetap memakai `InMemoryAsetRepository` bawaan tanpa diubah. Seluruh endpoint (`POST /api/aset`, `GET /api/aset`, `GET /api/aset/{kode}`, dan `DELETE /api/aset/{kode}`) sudah teruji lewat `Minggu12AsetApiTest`.

## Keputusan desain
1. **Pemisahan controller dan service**: `AsetController` tidak memuat logika bisnis atau pemilihan subclass aset; seluruh operasi didelegasikan ke `AsetService`. `POST /api/aset` mengembalikan `201 Created`, `DELETE /api/aset/{kode}` mengembalikan `204 No Content`.
2. **Pemetaan `AsetRequest` ke `AsetFactory`**: `petakanAtribut(AsetRequest)` memakai `switch` atas `JenisAset` dan menangani `kapasitas == null` pada `RUANG` dengan meneruskan `null` ke `AsetFactory.buat(...)` agar tidak terjadi `NullPointerException` saat pemanggilan `String.valueOf(...)`, sehingga kegagalan tetap berupa `IllegalArgumentException`.
3. **Penjagaan `null` dan kode ganda di `AsetService.buat`**: Sebelum memanggil `repository.cariByKode(...)`, dicek `permintaan.kode() != null` agar `ConcurrentHashMap` tidak melempar `NullPointerException`. Pengecekan kode ganda sudah disiapkan dengan melempar `AsetSudahAdaException` (pemetaan HTTP `409` menyusul di Minggu 13).
4. **Mapping `404` lewat `GlobalExceptionHandler`**: `AsetTidakDitemukanException` diterjemahkan ke `KesalahanApi` dengan status `404` agar `GET /api/aset/{kode}` dan `DELETE /api/aset/{kode}` konsisten mengembalikan `404` saat data tidak ditemukan.

## Kendala
Tidak ada kendala besar pada Minggu 12; seluruh tes Minggu 1–12 (`83` tes di `core`, termasuk `10` tes `Minggu11DaoTest` terhadap PostgreSQL lokal, serta `6` tes `Minggu12AsetApiTest` di `api`) langsung lulus dengan `0` skip.

## Penggunaan AI
- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: Implementasi `AsetService`, `AsetController`, handler `AsetTidakDitemukanException` pada `GlobalExceptionHandler`, pengecekan tes dengan `.\scripts\uji.ps1 -Minggu 12`, serta penyusunan draf `catatan/minggu-12.md`.
- Prompt utama:
  1. "Jelaskan alur request HTTP POST /api/aset dan GET /api/aset/{kode} dari AsetController ke AsetService, AsetFactory, InMemoryAsetRepository, hingga kembali menjadi AsetResponse atau KesalahanApi 404."
  2. "Periksa petakanAtribut() dan buat() di AsetService.java: apa yang terjadi jika kapasitas bernilai null, jenis null, atau kode sudah ada? Jelaskan apakah masih ada celah NullPointerException."
- Yang saya ubah atau tolak dari saran AI, dan alasannya: (isi setelah Anda meninjau ulang baris demi baris kode yang dibuat dan menyesuaikannya sendiri)
- Satu hal yang saya pahami lebih baik sekarang: (isi dengan pemahaman Anda sendiri, misalnya alur request dari `AsetController` -> `AsetService` -> `AsetFactory`/`AsetRepository` serta cara `@RestControllerAdvice` mengubah exception menjadi respons HTTP `404`)
