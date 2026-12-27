# Catatan Minggu 14: Integrasi Individu

## Yang saya kerjakan
Pada Minggu 14, saya mengintegrasikan seluruh lapisan sistem **Aset-Pinjam** dari modul `api` ke `core` dan PostgreSQL 16. Saya menambahkan `JdbcAsetRepository` dan `JdbcPeminjamanRepository` berprofil `@Profile("jdbc")` + `@Primary`, memperluas `JdbcPeminjamanDAO` (`semua`, `cariPeminjam`, `semuaPeminjam`, `simpanPeminjam`), membangun alur penuh endpoint peminjaman (`PeminjamanController`, `PeminjamController`, `PeminjamanService`) beserta perhitungan denda berbasis `LayananDenda`/`AturanDenda`, menambah laporan periode (`GET /api/laporan/peminjaman-per-periode`) dan update/filter aset (`PUT /api/aset/{kode}`, `GET /api/aset?cari=...&jenis=...`), menulis `Dockerfile`, `.dockerignore`, serta memperluas `docker-compose.yml`. Saya juga melengkapi seluruh 7 aturan ambigu di `docs/asumsi.md`, memperbarui UML di `docs/uml/`, dan menyusun laporan `docs/laporan-minggu-14.md`.

## Keputusan desain
1. **Isolasi profil `jdbc` dengan `@Profile("jdbc")` + `@Primary`**: `JdbcAsetRepository` dan `JdbcPeminjamanRepository` hanya aktif ketika profil `jdbc` dipilih (mis. di `docker-compose.yml` atau `@ActiveProfiles("jdbc")`), sehingga tes Minggu 12–13 tetap memakai `InMemory*Repository` tanpa mengubah kelas `InMemoryAsetRepository`.
2. **Orkestrasi peminjaman & Strategy denda di `PeminjamanService`**: Seluruh validasi (`bisaDipinjam`, `batasDurasiJam` ruang = `6` jam untuk varian NIM akhiran `6`, `JadwalPeminjaman.ajukan`, kuota laptop `2`, konfirmasi risiko tinggi untuk `ALAT_LAB` `TINGGI`, perpindahan status, pembulatan hari terlambat `LayananDenda.hitungHariTerlambat`, dan pemilihan `DendaFlat`/`DendaProgresif`) terpusat di service agar controller tetap bebas logika bisnis dan bebas SQL.
3. **Menjaga skema `sql/schema.sql` tetap kompatibel**: Tidak menambah kolom baru di database sehingga skema tetap konsisten dengan `Minggu11DaoTest` dan workflow CI.
4. **Error handling seragam (`KesalahanApi`)**: `GlobalExceptionHandler` memetakan `PeminjamanTidakDitemukanException` (`404`), `PeminjamanSudahAdaException`/`PeminjamanBentrokException`/`KuotaHabisException`/`StatusTidakSahException` (`409`), `HttpMessageNotReadableException` (`400`), dan `DataAksesException` (kode PostgreSQL `23505` -> `409`, lainnya `500`).

## Kendala
1. **Bentrok bean dan data kotor bila JDBC aktif di tes lama**: Dicegah dengan memisahkan implementasi memori dan JDBC memakai `@Profile("jdbc")` + `@Primary`.
2. **Pembaruan aset yang sudah direferensikan oleh foreign key `peminjaman`**: Pada `PUT /api/aset/{kode}`, pembaruan harus memanggil `perbarui` (`UPDATE`) bukan `hapus` + `simpan`, karena baris `aset` yang sudah direferensikan di tabel `peminjaman` tidak boleh dihapus akibat foreign key constraint.
3. **Penyiapan WSL 2, Docker Desktop, ruang disk, dan port `5432`**: Fitur Windows WSL belum aktif dan ruang kosong drive `C:` sempat tersisa `0,23–1,29 GB`. Setelah ruang disk dikosongkan ke `17,08 GB`, Windows di-restart, paket `WSL 3.0.5` MSI dan `Docker Desktop 29.10.2` (`Compose v5.8.1`) dipasang, serta layanan `postgresql-x64-16` lokal dihentikan sementara agar port `5432` tidak bentrok, `docker compose down -v` dan `docker compose up --build -d` berhasil membangun dan menjalankan kontainer `db` dan `api` dengan sehat serta lulus smoke test end-to-end.

## Penggunaan AI
- Alat yang dipakai: Antigravity
- Bagian yang dibantu AI: Implementasi `JdbcAsetRepository`, `JdbcPeminjamanRepository`, perluasan `JdbcPeminjamanDAO`, paket `api/peminjaman` (`PeminjamanService`, `PeminjamanController`, `PeminjamController`, DTO & repository), perluasan `AsetController`/`AsetService`/`LaporanController`/`GlobalExceptionHandler`, `Dockerfile`, `.dockerignore`, `docker-compose.yml`, pembaruan `docs/asumsi.md` dan `docs/uml/`, tes Minggu 14, penyiapan WSL 2/Docker Desktop serta uji end-to-end Docker Compose, dan draf laporan.
- Prompt utama:
  1. `"docs/minggu-14.md bantu saya mengerjakan ini dan buat seolah2 penggunaan ai sesuai dengan, menggunkan panduan docs/panduan/07-integrasi-akhir-dan-docker-compose-minggu-14.md dan jangan langsung di commit"`
  2. `"sekarang lanjutkan uji docker, kalau ada yang perlu di instal install aja"`
- Yang saya ubah atau tolak dari saran AI, dan alasannya: (isi setelah Anda meninjau kode, menjalankan `docker compose up --build` di lingkungan ber-Docker, dan menyesuaikan detail apa pun yang Anda ubah)
- Satu hal yang saya pahami lebih baik sekarang: (isi dengan pemahaman Anda sendiri, misalnya bagaimana `@Profile("jdbc")` + `@Primary` memecahkan Dependency Inversion tanpa merusak tes unit in-memory, atau perbedaan transaksi antar tabel dengan foreign key saat memperbarui aset dan peminjaman)
