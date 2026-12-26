# Catatan Minggu 13: REST API Lanjutan dan Modern OOP

## Yang saya kerjakan
Pada Minggu 13, saya melengkapi validasi input menggunakan Jakarta Validation pada `AsetRequest` dan `@Valid` pada `AsetController.buat(...)`, menyeragamkan pemetaan exception ke bentuk `KesalahanApi` di `GlobalExceptionHandler` (`400`, `404`, `409`), mengimplementasikan laporan `GET /api/laporan/aset-per-jenis` memakai Java Stream di `LaporanController`, serta menambahkan record generik `Halaman<T>` di `api/src/main/java/id/ac/upb/asetpinjam/api/common/Halaman.java`.

## Keputusan desain
1. **Validasi pada `AsetRequest`**: Anotasi `@NotNull` dipasang pada `jenis`, sedangkan `@NotBlank` pada `kode` dan `nama`. Atribut khusus jenis (`kapasitas`, `spesifikasi`, `nomorInventaris`, `laboratorium`, `tingkatRisiko`) dibiarkan tanpa `@NotNull`/`@NotBlank` agar permintaan untuk satu jenis aset tidak ditolak karena field jenis lain kosong; validasi per jenis tetap dijalankan oleh `AsetFactory.buat(...)` dan dipetakan ke HTTP `400`.
2. **Error global seragam (`KesalahanApi`)**: `GlobalExceptionHandler` menangani `MethodArgumentNotValidException` (`400` dengan `LinkedHashMap` berisi pesan per field), `IllegalArgumentException` (`400`), `AsetTidakDitemukanException` (`404`), dan `AsetSudahAdaException` (`409`). `putIfAbsent` dipakai pada error validasi agar tidak terjadi konflik kunci bila satu field memiliki lebih dari satu pelanggaran.
3. **Laporan dengan Stream**: `LaporanController.asetPerJenis()` menggunakan `repository.semua().stream().collect(Collectors.groupingBy(aset -> aset.getJenis().name(), Collectors.counting()))`.
4. **Generics (`Halaman<T>`)**: Dibuat record generik `Halaman<T>(List<T> isi, int halaman, int ukuran, long total)` beserta factory method `Halaman.dari(List<T>, int, int)` agar pembungkusan hasil daftar berhalaman bersifat *type-safe*, *immutable* (`List.copyOf`), dan dapat dipakai ulang untuk berbagai tipe respons API tanpa membuat kelas pembungkus terpisah per model.

## Kendala
Tidak ada kendala teknis pada Minggu 13; seluruh tes Minggu 1–13 langsung lulus (`83` tes di `core` termasuk `10` tes `Minggu11DaoTest` dengan database lokal, serta `13` tes di `api` yang terdiri dari `6` tes Minggu 12 dan `7` tes Minggu 13).

## Penggunaan AI
- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: Penambahan anotasi validasi pada `AsetRequest`, `@Valid` pada `AsetController`, handler `400`/`409` pada `GlobalExceptionHandler`, implementasi `LaporanController.asetPerJenis()`, pembuatan record generik `Halaman<T>`, eksekusi `.\scripts\uji.ps1 -Minggu 13`, serta penyusunan draf `catatan/minggu-13.md`.
- Prompt utama:
  1. Jelaskan mengapa @NotNull/@NotBlank hanya dipasang pada jenis, kode, dan nama di AsetRequest.java, serta alur dari @Valid di AsetController sampai MethodArgumentNotValidException berubah menjadi JSON KesalahanApi 400.
  2. Jelaskan cara kerja Collectors.groupingBy(aset -> aset.getJenis().name(), Collectors.counting()) di LaporanController.asetPerJenis() dan perilaku endpoint saat data kosong.
- Yang saya ubah atau tolak dari saran AI, dan alasannya: (isi setelah Anda meninjau ulang baris demi baris kode Minggu 13 dan menyesuaikannya sendiri)
- Satu hal yang saya pahami lebih baik sekarang: (isi dengan pemahaman Anda sendiri, misalnya mengapa validasi atribut spesifik jenis tidak diberi `@NotNull` di `AsetRequest`, cara kerja `Collectors.groupingBy` dengan `counting()`, atau manfaat generics `Halaman<T>`)
