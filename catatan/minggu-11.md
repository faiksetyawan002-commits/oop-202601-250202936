# Catatan Minggu 11: Persistensi Data: DAO dan JDBC

## Yang saya kerjakan
Pada Minggu 11, saya mengimplementasikan `JdbcAsetDAO` dan `JdbcPeminjamanDAO` di `core/src/main/java/id/ac/upb/asetpinjam/dao/` menggunakan PostgreSQL JDBC. Seluruh query SQL memakai `PreparedStatement` dengan placeholder `?`, dibungkus `try-with-resources`, dan mengonversi `SQLException` menjadi `DataAksesException`. Objek aset dari baris database direkonstruksi melalui `AsetFactory` (Minggu 10), sedangkan pada `JdbcPeminjamanDAO` data peminjam dimuat lewat `JOIN` dan aset dimuat lewat `AsetDAO` yang disuntikkan.

## Keputusan desain
1. **Pemetaan single-table inheritance untuk `aset`**: Tetap menggunakan skema `sql/schema.sql` bawaan (satu tabel `aset` dengan kolom pembeda `jenis` dan kolom atribut spesifik nullable). Helper `isiAtributSpesifik(...)` mengisi `null` menggunakan `Types.INTEGER`/`Types.VARCHAR` untuk kolom yang tidak relevan pada jenis aset terkait.
2. **Rekonstruksi objek via `AsetFactory`**: `petakanBaris(ResultSet)` membaca `kode`, `nama`, dan `jenis`, lalu memanggil `AsetFactory.buat(...)` sesuai `JenisAset`, kemudian memulihkan `status` dan `kondisi` dengan `setStatus` serta `setKondisi`.
3. **Pemisahan koneksi pada `JdbcPeminjamanDAO.cariById`**: Data baris `peminjaman` dan `peminjam` (melalui `JOIN peminjam`) disalin terlebih dahulu ke variabel lokal di dalam `try-with-resources`, baru setelah koneksi ditutup `asetDao.cariByKode(...)` dipanggil agar tidak menahan dua koneksi database sekaligus. Status peminjaman dipulihkan lewat `setStatusDariPenyimpanan(...)`, bukan `ubahStatus(...)`.
4. **Tidak ada SQL di luar kelas DAO**: Seluruh string SQL disimpan sebagai konstanta `private static final` di masing-masing kelas DAO.

## Kendala
WSL 2 belum aktif di komputer lokal sehingga Docker Desktop belum dapat langsung dipakai tanpa restart Windows. Sebagai alternatif sementara sesuai panduan Minggu 11, PostgreSQL 16 dipasang langsung secara lokal, role dan database `asetpinjam` dibuat manual, lalu `sql/schema.sql` dan `sql/seed.sql` dijalankan lewat `psql`. Selain itu, unduhan via `winget` sempat macet (0 byte) sehingga installer diunduh langsung dengan `curl`. Setelah `.env` dibuat dan `DB_URL`/`DB_USER`/`DB_PASSWORD` dimuat, `Minggu11DaoTest` berjalan penuh dan lulus (`Tests run: 10, Failures: 0, Errors: 0, Skipped: 0`). Docker Desktop tetap perlu dipasang sebelum Minggu 14.

## Penggunaan AI
- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: Implementasi penuh `JdbcAsetDAO` (termasuk `isiAtributSpesifik` dan `petakanBaris`) dan `JdbcPeminjamanDAO`, pengecekan kompilasi/tes Maven, serta penyusunan draf `catatan/minggu-11.md`.
- Prompt utama:
1. Jelaskan baris demi baris isi JdbcAsetDAO.java dan JdbcPeminjamanDAO.java, khususnya bagaimana PreparedStatement mencegah SQL injection, alasan penutupan koneksi sebelum asetDao.cariByKode(), dan apakah ada edge case yang belum tertangani."

2. Bantu saya merancang unit test tambahan di mahasiswa/ untuk memverifikasi simpan-cari AlatLab (laboratorium dan tingkat_risiko) serta perilaku perbaruiStatus ketika ID tidak ditemukan pada JdbcPeminjamanDAO."

3. Jelaskan alur exception ketika kode aset ganda disimpan ke PostgreSQL (SQLState 23505) sampai berubah menjadi DataAksesException, lalu tunjukkan bagian mana yang menangani SQLException di JdbcAsetDAO."
- Yang saya ubah atau tolak dari saran AI, dan alasannya: (isi setelah Anda meninjau ulang baris demi baris kode DAO, menjalankan `Minggu11DaoTest` dengan PostgreSQL aktif, dan menyesuaikan bagian yang Anda ubah)
- Satu hal yang saya pahami lebih baik sekarang: (isi dengan pemahaman Anda sendiri, misalnya mengapa `PreparedStatement` mencegah SQL injection seperti `"X'; DROP TABLE aset;--"` atau mengapa koneksi peminjaman ditutup sebelum memanggil `asetDao.cariByKode(...)`)
