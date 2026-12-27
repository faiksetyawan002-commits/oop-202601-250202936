# Laporan Singkat Minggu 14: Integrasi Akhir dan Docker Compose

## 1. Tujuan dan Ruang Lingkup
Minggu 14 bertujuan menyatukan seluruh lapisan aplikasi **Aset-Pinjam**—mulai dari REST API (`api/`), lapisan layanan dan aturan bisnis, DAO JDBC (`core/`), hingga basis data **PostgreSQL 16**—serta menyiapkan kemasan kontainer (`Dockerfile` dan `docker-compose.yml`) agar sistem siap dijalankan dari nol.

Ruang lingkup yang dikerjakan dan status pemenuhan kebutuhan fungsional (**FR-1** s.d. **FR-7**):
- **FR-1 (Kelola aset: tambah, ubah, hapus, cari)** — **Terpenuhi:** `POST /api/aset`, `GET /api/aset` (dengan filter opsional `?cari=&jenis=`), `GET /api/aset/{kode}`, `PUT /api/aset/{kode}`, dan `DELETE /api/aset/{kode}`.
- **FR-2 (Ajukan peminjaman)** — **Terpenuhi:** `POST /api/peminjaman` beserta pengelolaan peminjam di `POST`/`GET /api/peminjam` (memakai `P-01` bawaan dari `sql/seed.sql`).
- **FR-3 (Validasi pengajuan: bentrok, kuota, batas durasi)** — **Terpenuhi:** `PeminjamanService.ajukan(...)` memvalidasi kelayakan aset, batas durasi ruang (`Varian.aktif().batasDurasiJam` = `6` jam untuk NIM `250202936`), serta bentrok jadwal dan kuota laptop (`2`) melalui `JadwalPeminjaman`.
- **FR-4 (Persetujuan sesuai jenis aset)** — **Terpenuhi:** `POST /api/peminjaman/{id}/setujui` mengecek ulang kuota laptop pada `DISETUJUI`/`DIPINJAM` dan mewajibkan `konfirmasiRisikoTinggi=true` khusus `ALAT_LAB` dengan `TingkatRisiko.TINGGI`, serta `POST /api/peminjaman/{id}/tolak` dan `/batal`.
- **FR-5 (Serah terima dan pengembalian)** — **Terpenuhi:** `POST /api/peminjaman/{id}/pinjam` mengecek ulang `aset.bisaDipinjam()` lalu mengubah status aset menjadi `DIPINJAM`; `POST /api/peminjaman/{id}/kembalikan` memulihkan status aset (`TERSEDIA` atau `RUSAK` jika `RUSAK_BERAT`).
- **FR-6 (Hitung denda dengan Strategy yang bisa diganti)** — **Terpenuhi:** `PeminjamanService.kembalikan(...)` memilih `DendaFlat` atau `DendaProgresif` lewat `LayananDenda` berdasarkan `tipeDenda` pada request pengembalian dan membulatkan keterlambatan lewat `LayananDenda.hitungHariTerlambat(...)`.
- **FR-7 (Laporan per periode dan per jenis)** — **Terpenuhi:** `GET /api/laporan/aset-per-jenis` dan `GET /api/laporan/peminjaman-per-periode?dari=...&sampai=...` berbasis Java Stream (`Collectors.groupingBy` dan `counting`).

## 2. Desain
Arsitektur mengikuti pemisahan lapis tegas (`Controller -> Service -> Repository -> DAO -> PostgreSQL 16`):

```mermaid
flowchart TB
    Client[Klien / Swagger UI] -->|HTTP + JSON| Ctrl[AsetController / PeminjamanController / LaporanController]
    Ctrl -->|DTO + Valid| Svc[AsetService / PeminjamanService]
    Svc -->|Domain + Strategy + Jadwal| Repo[AsetRepository / PeminjamanRepository]
    Repo -->|Default profile| Mem[InMemoryAsetRepository / InMemoryPeminjamanRepository]
    Repo -->|Profile jdbc + Primary| JdbcRepo[JdbcAsetRepository / JdbcPeminjamanRepository]
    JdbcRepo --> DAO[JdbcAsetDAO / JdbcPeminjamanDAO]
    DAO -->|PreparedStatement| DB[(PostgreSQL 16)]
```

Komponen kunci:
- **Repository JDBC terisolasi profil (`@Profile("jdbc")` + `@Primary`)**: Memungkinkan integrasi penuh ke PostgreSQL tanpa merusak tes unit in-memory Minggu 12–13.
- **Konfigurasi kontainer**: `Dockerfile` memakai multi-stage build (`maven:3-eclipse-temurin-21` -> `eclipse-temurin:21-jre`), dilengkapi `.dockerignore` agar `.env`, `.git/`, `target/`, dan dokumentasi tidak ikut masuk ke image. `docker-compose.yml` menyalakan service `db` (dengan `healthcheck` `pg_isready`) dan `api` (`SPRING_PROFILES_ACTIVE=jdbc`, `DB_URL=jdbc:postgresql://db:5432/asetpinjam`, bergantung pada `condition: service_healthy`).
- **UML terbaru**: [`class-diagram.md`](uml/class-diagram.md) dan [`sequence-peminjaman.md`](uml/sequence-peminjaman.md) sudah diperbarui agar sinkron dengan kode akhir modul `core` dan `api`.

## 3. Hasil
Seluruh tes otomatis Minggu 1–14 lulus **100%** (termasuk pengujian integrasi JDBC terhadap PostgreSQL 16 lokal yang berjalan pada port `5432`):

```text
.\scripts\uji.ps1 -Minggu 14
- asetpinjam-core : Tests run: 88, Failures: 0, Errors: 0, Skipped: 0
  (termasuk AturanAmbiguLengkapTest: 5/5 dan Minggu11DaoTest: 10/10)
- asetpinjam-api  : Tests run: 23, Failures: 0, Errors: 0, Skipped: 0
  (Minggu12AsetApiTest: 6/6, Minggu13LanjutanApiTest: 7/7,
   Minggu14PeminjamanApiTest: 9/9, Minggu14JdbcIntegrasiTest: 1/1)
BUILD SUCCESS
```

Build paket fat JAR untuk tahap `Dockerfile` (`mvn -B -ntp -pl api -am package -DskipTests`) juga selesai dengan status **BUILD SUCCESS** menghasilkan `api/target/asetpinjam-api-0.1.0.jar`.

Pengujian langsung dari nol dengan **Docker Compose** (`docker compose down -v` lalu `docker compose up --build -d`) juga telah berjalan penuh di **Docker Desktop 29.10.2 / Compose v5.8.1**:
- Kontainer `db` (`postgres:16`) berstatus `healthy` dan otomatis memuat `sql/schema.sql` serta `sql/seed.sql` (`P-01`).
- Kontainer `api` (`oop-202601-250202936-api`) aktif pada port `8080`, dengan `/swagger-ui/index.html` dan `/v3/api-docs` merespons `200`.
- Smoke test end-to-end terverifikasi: `POST /api/aset` (`R-DOCKER`, `L-DOCKER`), `docker compose restart api` tetap mempertahankan data di PostgreSQL, `POST /api/peminjaman` (`DIAJUKAN`), penolakan bentrok mengembalikan HTTP `409` (`KesalahanApi`), `setujui` -> `pinjam` -> `kembalikan` terlambat 2 hari memakai `PROGRESIF` menghitung `denda: 15000` dan memulihkan status aset menjadi `TERSEDIA`, serta laporan `/api/laporan/aset-per-jenis` dan `/api/laporan/peminjaman-per-periode` sesuai.

- **Tautan commit:** _(isi dengan tautan/hash commit `minggu-14: ...` setelah melakukan commit)_

## 4. Keputusan dan Asumsi
Seluruh 7 aturan ambigu dari [`docs/aturan-bisnis.md`](aturan-bisnis.md) serta keputusan integrasi telah dijawab di [`docs/asumsi.md`](asumsi.md), masing-masing disertai kelas dan metode tes pembuktinya:
- **A-01** (`BatasBentrokTest`), **A-02** (`Minggu02AsetTest`, `PolaDesainDanAsumsiTest`), **A-03** (`AturanAmbiguLengkapTest`: pembulatan ke atas per 24 jam penuh), **A-04** (`AturanAmbiguLengkapTest`: boleh pinjam aset sama dua kali sehari jika tidak bentrok), **A-05** (`Minggu05AbstraksiTest`, `PolaDesainDanAsumsiTest`), **A-06** (`AturanAmbiguLengkapTest`, `Minggu14PeminjamanApiTest`: peminjam terakhir menanggung kerusakan; kondisi `RUSAK_BERAT` mengubah status aset menjadi `RUSAK`), **A-07** (`BatasBentrokTest`, `PengajuanDanKuotaTest`), **A-08** (`AturanAmbiguLengkapTest`, `Minggu14PeminjamanApiTest`: serah terima ditolak bila aset rusak setelah disetujui), **A-09** (`AturanAmbiguLengkapTest`, `Minggu14PeminjamanApiTest`: `DIAJUKAN` tidak bisa langsung `DIBATALKAN`; batal `< 1` jam ditandai mendadak tanpa denda uang), dan **A-10** (persetujuan per jenis & profil `jdbc`).

## 5. Kendala dan Solusi
1. **Konflik bean Spring & rusaknya isolasi tes Minggu 12–13 jika `JdbcAsetRepository` langsung aktif sebagai default**: Penambahan implementasi JDBC kedua untuk `AsetRepository` berisiko memicu `NoUniqueBeanDefinitionException` dan mengotori database antar metode tes lama. **Solusi:** Memasang `@Profile("jdbc")` dan `@Primary` pada `JdbcAsetRepository` serta `JdbcPeminjamanRepository`, sehingga profil default tetap memakai `InMemory*Repository` sedangkan mode produksi/Docker dan `Minggu14JdbcIntegrasiTest` aktif memakai PostgreSQL.
2. **Pembaruan aset yang sudah direferensikan oleh foreign key `peminjaman` (`FR-1`)**: Menghapus lalu menyimpan ulang baris `aset` gagal pada PostgreSQL karena constraint `peminjaman.aset_kode REFERENCES aset (kode)`. **Solusi:** Menambahkan metode `perbarui(Aset)` di `AsetRepository` yang pada jalur `jdbc` memanggil `JdbcAsetDAO.perbarui(Aset)` (`UPDATE ... WHERE kode = ?`), sehingga pembaruan status menjadi `DIPINJAM` atau `RUSAK` tetap menjaga integritas referensial.
3. **Penyiapan WSL 2, Docker Desktop, ruang disk, dan port `5432`**: Fitur Windows WSL awalnya belum terpasang, `winget` macet pada Delivery Optimization, ruang kosong drive `C:` sempat habis (`0,23–1,29 GB`), dan PostgreSQL 16 lokal memakai port `5432`. **Solusi:** Mengosongkan ruang disk ke `17,08 GB`, me-restart Windows setelah mengaktifkan fitur WSL/VirtualMachinePlatform, memasang paket resmi `WSL 3.0.5` MSI dan `Docker Desktop 29.10.2`, menghentikan sementara service `postgresql-x64-16`, lalu menjalankan `docker compose down -v` dan `docker compose up --build -d` beserta smoke test end-to-end sampai seluruh kontainer sehat dan semua skenario lulus.
4. **Penanganan duplikasi kunci PostgreSQL (`SQLState 23505`) saat lewat jalur REST API**: Kesalahan duplikat yang tertangkap oleh `DataAksesException` perlu tampil sebagai respons konflik `409` yang konsisten. **Solusi:** Menambahkan pengecekan `SQLException` dengan `SQLState "23505"` di `GlobalExceptionHandler` untuk memetakan pelanggaran unique key menjadi HTTP `409` berformat `KesalahanApi`.

## 6. Refleksi
Jika mengulang proyek ini dari awal, saya akan mengaktifkan WSL 2 dan Docker Desktop sejak Minggu 11 agar seluruh uji integrasi kontainer (`docker compose up --build` dari volume kosong) dapat dijalankan berulang kali di setiap fase pengembangan tanpa perlu penyesuaian lingkungan lokal terpisah.