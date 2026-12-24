# Laporan Singkat Minggu 11: Persistensi Data (DAO dan JDBC)

## 1. Tujuan dan Ruang Lingkup
Pada Minggu 11, fokus pekerjaan adalah memisahkan akses data dari logika bisnis menggunakan pola **DAO (Data Access Object)** dan menghubungkan aplikasi ke **PostgreSQL 16** melalui **JDBC** secara aman. Ruang lingkup yang dikerjakan meliputi:
- Implementasi [`JdbcAsetDAO`](../core/src/main/java/id/ac/upb/asetpinjam/dao/JdbcAsetDAO.java) (`simpan`, `cariByKode`, `semua`, `perbarui`, `hapus`).
- Implementasi [`JdbcPeminjamanDAO`](../core/src/main/java/id/ac/upb/asetpinjam/dao/JdbcPeminjamanDAO.java) (`simpan`, `cariById`, `perbaruiStatus`).
- Penyiapan database `asetpinjam` lokal dengan `sql/schema.sql` dan `sql/seed.sql`, serta konfigurasi `.env`.
- Verifikasi otomatis melalui `Minggu11DaoTest` dan regresi tes Minggu 1–10.

## 2. Desain
Seluruh query SQL ditempatkan hanya di dalam kelas DAO sebagai konstanta `private static final`. Pemisahan tanggung jawabnya:

```mermaid
flowchart LR
    Test[Service / Minggu11DaoTest] --> AsetDAO[AsetDAO]
    Test --> PinjamDAO[PeminjamanDAO]
    AsetDAO -.-> JdbcAset[JdbcAsetDAO]
    PinjamDAO -.-> JdbcPinjam[JdbcPeminjamanDAO]
    JdbcAset --> Factory[AsetFactory]
    JdbcPinjam --> AsetDAO
    JdbcAset --> Koneksi[Koneksi.baru]
    JdbcPinjam --> Koneksi
    Koneksi --> DB[(PostgreSQL 16)]
```

Poin desain utama:
- **Keamanan & manajemen resource**: Seluruh query menggunakan `PreparedStatement` dengan placeholder `?` (mencegah SQL injection), dibungkus `try-with-resources`, dan membungkus `SQLException` menjadi `DataAksesException`.
- **`JdbcAsetDAO`**: Menggunakan skema *single-table inheritance* bawaan `sql/schema.sql`. Helper `isiAtributSpesifik(...)` mengisi kolom spesifik sesuai tipe aset (`Ruang`, `Laptop`, `AlatLab`) dan menyetel `null` (`Types.INTEGER`/`Types.VARCHAR`) untuk kolom yang tidak relevan. Helper `petakanBaris(...)` merekonstruksi objek via `AsetFactory.buat(...)` lalu memulihkan `status` dan `kondisi`.
- **`JdbcPeminjamanDAO`**: `cariById` mengambil data `peminjaman` dan `peminjam` dalam satu query `JOIN`, menyalin nilainya ke variabel lokal lalu menutup koneksi terlebih dahulu sebelum memanggil `asetDao.cariByKode(...)` agar tidak menahan dua koneksi database sekaligus. Status peminjaman dipulihkan lewat `setStatusDariPenyimpanan(...)` (bukan `ubahStatus`).

## 3. Hasil
Seluruh aturan pasti pada `docs/minggu-11.md` telah diuji terhadap database PostgreSQL 16 aktif (`DB_URL`, `DB_USER`, dan `DB_PASSWORD` dimuat dari `.env`):

```text
Running id.ac.upb.asetpinjam.Minggu11DaoTest
Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Pengujian yang lulus mencakup simpan-cari `Ruang` dan `Laptop`, kode tidak ditemukan, daftar `semua`, pembaruan nama/status/kondisi, hapus (`true` lalu `false`), kode ganda melempar `DataAksesException`, input SQL injection (`"X'; DROP TABLE aset;--"` tersimpan apa adanya tanpa menghapus tabel), serta simpan-baca dan perbarui status `Peminjaman`. Seluruh regresi Minggu 1–10 juga hijau (`73` tes lulus, `0` gagal, `0` skip).

- **Tautan commit:** _(isi dengan tautan/hash commit `minggu-11: ...` setelah Anda melakukan commit)_

## 4. Keputusan dan Asumsi
- Menggunakan skema `sql/schema.sql` bawaan tanpa menambah kolom/tabel (satu tabel `aset` dengan kolom pembeda `jenis`).
- Keputusan normalisasi kode dan nama aset tetap mengacu pada **A-02** di [`docs/asumsi.md`](asumsi.md) (`kode` dan `nama` diteruskan apa adanya ke `AsetFactory` tanpa `.trim()`/perubahan huruf besar).
- Data `peminjam` pada `JdbcPeminjamanDAO.cariById` dimuat melalui `JOIN peminjam` untuk menghindari query tambahan per baris.

## 5. Kendala dan Solusi
1. **WSL 2 belum aktif untuk Docker Desktop**: Sebagai alternatif sementara sesuai panduan Minggu 11, PostgreSQL 16 dipasang langsung secara lokal, role dan database `asetpinjam` dibuat manual, lalu `sql/schema.sql` dan `sql/seed.sql` dijalankan via `psql`. Docker Desktop tetap perlu disiapkan sebelum Minggu 14.
2. **Unduhan `winget` macet (0 byte)**: Diatasi dengan mengunduh installer PostgreSQL 16 langsung dari EnterpriseDB menggunakan `curl`, lalu memasangnya secara *unattended*.
3. **Tes `Minggu11DaoTest` sempat ter-skip**: Awalnya muncul `Skipped: 10` karena `DB_URL` belum diatur di sesi terminal; diatasi dengan membuat `.env` dari `.env.example` dan memuat variabelnya ke PowerShell sebelum menjalankan Maven.

## 6. Refleksi
Jika mengulang dari awal, saya akan menyiapkan Docker Desktop/WSL 2 lebih awal agar lingkungan database lokal langsung identik dengan kebutuhan Minggu 14 (`docker compose up`), serta menambahkan unit test khusus untuk memastikan simpan-cari `AlatLab` (kolom `laboratorium` dan `tingkat_risiko`) juga ikut terverifikasi otomatis.
