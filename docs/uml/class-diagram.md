# Class Diagram — Aset-Pinjam (Akhir / Minggu 14)

Diagram ini memodelkan struktur kelas lengkap sistem **Aset-Pinjam** mencakup modul **`core/`** (model, aturan denda, jadwal, factory, dan DAO JDBC) serta modul **`api/`** (REST controller, service, repository in-memory/JDBC, laporan stream, dan global exception handler).

## Sumber Diagram

Berkas sumber Mermaid mentah: [`class-diagram.mmd`](./class-diagram.mmd).

```mermaid
classDiagram
    direction TB

    namespace kontrak {
        class DapatDipinjam {
            <<interface>>
            +bisaDipinjam() boolean
        }
        class AturanDenda {
            <<interface>>
            +hitung(Aset aset, int hariTerlambat) long
        }
    }

    namespace model {
        class Aset {
            <<abstract>>
            -String kode
            -String nama
            -StatusAset status
            -Kondisi kondisi
            +Aset(String kode, String nama)
            +getKode() String
            +getNama() String
            +getStatus() StatusAset
            +getKondisi() Kondisi
            +setNama(String nama) void
            +setStatus(StatusAset status) void
            +setKondisi(Kondisi kondisi) void
            +bisaDipinjam() boolean
            +getJenis()* JenisAset
            +hitungDenda(int hariTerlambat)* long
            #hitungDendaDenganMultiplier(int hariTerlambat, long multiplier) long
        }
        class Ruang {
            -int kapasitas
            +Ruang(String kode, String nama, int kapasitas)
            +getKapasitas() int
            +getJenis() JenisAset
            +hitungDenda(int hariTerlambat) long
        }
        class Laptop {
            -String spesifikasi
            -String nomorInventaris
            +Laptop(String kode, String nama, String spesifikasi, String nomorInventaris)
            +getSpesifikasi() String
            +getNomorInventaris() String
            +getJenis() JenisAset
            +hitungDenda(int hariTerlambat) long
        }
        class AlatLab {
            -String laboratorium
            -TingkatRisiko tingkatRisiko
            +AlatLab(String kode, String nama, String laboratorium, TingkatRisiko tingkatRisiko)
            +getLaboratorium() String
            +getTingkatRisiko() TingkatRisiko
            +getJenis() JenisAset
            +hitungDenda(int hariTerlambat) long
        }
        class Peminjam {
            <<record>>
            -String id
            -String nama
            +Peminjam(String id, String nama)
            +id() String
            +nama() String
        }
        class Peminjaman {
            -String id
            -Peminjam peminjam
            -Aset aset
            -LocalDateTime mulai
            -LocalDateTime selesai
            -StatusPeminjaman status
            +Peminjaman(String id, Peminjam peminjam, Aset aset, LocalDateTime mulai, LocalDateTime selesai)
            +getId() String
            +getPeminjam() Peminjam
            +getAset() Aset
            +getMulai() LocalDateTime
            +getSelesai() LocalDateTime
            +getStatus() StatusPeminjaman
            +setStatusDariPenyimpanan(StatusPeminjaman status) void
            +ubahStatus(StatusPeminjaman baru) void
        }
        class JenisAset {
            <<enumeration>>
            RUANG
            LAPTOP
            ALAT_LAB
        }
        class StatusAset {
            <<enumeration>>
            TERSEDIA
            DIPINJAM
            RUSAK
        }
        class Kondisi {
            <<enumeration>>
            BAIK
            RUSAK_RINGAN
            RUSAK_BERAT
        }
        class StatusPeminjaman {
            <<enumeration>>
            DIAJUKAN
            DISETUJUI
            DITOLAK
            DIBATALKAN
            DIPINJAM
            TERLAMBAT
            DIKEMBALIKAN
        }
        class TingkatRisiko {
            <<enumeration>>
            RENDAH
            SEDANG
            TINGGI
        }
    }

    namespace denda {
        class DendaFlat {
            +hitung(Aset aset, int hariTerlambat) long
        }
        class DendaProgresif {
            -int HARI_DENDA_FLAT$
            +hitung(Aset aset, int hariTerlambat) long
        }
        class LayananDenda {
            -AturanDenda aturan
            +LayananDenda(AturanDenda aturan)
            +hitung(Aset aset, int hariTerlambat) long
            +hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali)$ int
        }
    }

    namespace jadwal {
        class JadwalPeminjaman {
            -List~Peminjaman~ daftar
            -int kuotaLaptop
            +JadwalPeminjaman(int kuotaLaptop)
            +tambah(Peminjaman p) void
            +bentrok(Peminjaman baru) boolean
            +semuaUrutMulai() List~Peminjaman~
            +perAset() Map~String, List~Peminjaman~~
            +hapus(String id) boolean
            +ajukan(Peminjaman baru) void
        }
    }

    namespace config {
        class Varian {
            +String nim
            +String nama
            +int dendaPerHari
            +int batasDurasiJam
            +int kuotaLaptop
            +dariNim(String nim, String nama)$ Varian
            +aktif()$ Varian
        }
    }

    namespace factory {
        class AsetFactory {
            +buat(JenisAset jenis, String kode, String nama, String... atribut)$ Aset
        }
    }

    namespace dao {
        class AsetDAO {
            <<interface>>
            +simpan(Aset aset) void
            +cariByKode(String kode) Optional~Aset~
            +semua() List~Aset~
            +perbarui(Aset aset) void
            +hapus(String kode) boolean
        }
        class PeminjamanDAO {
            <<interface>>
            +simpan(Peminjaman peminjaman) void
            +cariById(String id) Optional~Peminjaman~
            +perbaruiStatus(String id, StatusPeminjaman status) boolean
        }
        class JdbcAsetDAO {
            -Supplier~Connection~ sumberKoneksi
            +JdbcAsetDAO(Supplier~Connection~ sumberKoneksi)
            +simpan(Aset aset) void
            +cariByKode(String kode) Optional~Aset~
            +semua() List~Aset~
            +perbarui(Aset aset) void
            +hapus(String kode) boolean
        }
        class JdbcPeminjamanDAO {
            -Supplier~Connection~ sumberKoneksi
            -AsetDAO asetDao
            +JdbcPeminjamanDAO(Supplier~Connection~ sumberKoneksi, AsetDAO asetDao)
            +simpan(Peminjaman peminjaman) void
            +cariById(String id) Optional~Peminjaman~
            +semua() List~Peminjaman~
            +perbaruiStatus(String id, StatusPeminjaman status) boolean
            +cariPeminjam(String id) Optional~Peminjam~
            +semuaPeminjam() List~Peminjam~
            +simpanPeminjam(Peminjam peminjam) void
        }
        class Koneksi {
            +baru()$ Connection
        }
    }

    namespace api_aset {
        class AsetRepository {
            <<interface>>
            +simpan(Aset aset) void
            +cariByKode(String kode) Optional~Aset~
            +semua() List~Aset~
            +perbarui(Aset aset) void
            +hapus(String kode) boolean
        }
        class InMemoryAsetRepository {
            -Map~String, Aset~ data
        }
        class JdbcAsetRepository {
            -JdbcAsetDAO dao
        }
        class AsetService {
            -AsetRepository repository
            +buat(AsetRequest permintaan) AsetResponse
            +cari(String kode) AsetResponse
            +cariDenganFilter(String kataKunci, JenisAset jenis) List~AsetResponse~
            +perbarui(String kode, AsetUpdateRequest permintaan) AsetResponse
            +hapus(String kode) void
        }
        class AsetController {
            -AsetService service
            +buat(AsetRequest permintaan) ResponseEntity~AsetResponse~
            +semua(String cari, JenisAset jenis) List~AsetResponse~
            +cari(String kode) AsetResponse
            +perbarui(String kode, AsetUpdateRequest permintaan) AsetResponse
            +hapus(String kode) ResponseEntity~Void~
        }
    }

    namespace api_peminjaman {
        class PeminjamanRepository {
            <<interface>>
            +simpan(Peminjaman peminjaman) void
            +cariById(String id) Optional~Peminjaman~
            +semua() List~Peminjaman~
            +perbaruiStatus(String id, StatusPeminjaman status) boolean
            +cariPeminjamById(String id) Optional~Peminjam~
            +semuaPeminjam() List~Peminjam~
            +simpanPeminjam(Peminjam peminjam) void
        }
        class InMemoryPeminjamanRepository {
            -Map~String, Peminjaman~ daftarPeminjaman
            -Map~String, Peminjam~ daftarPeminjam
        }
        class JdbcPeminjamanRepository {
            -JdbcPeminjamanDAO dao
        }
        class PeminjamanService {
            -PeminjamanRepository peminjamanRepository
            -AsetRepository asetRepository
            +daftarkanPeminjam(PeminjamRequest permintaan) Peminjam
            +ajukan(AjukanPeminjamanRequest permintaan) PeminjamanResponse
            +setujui(String id, PersetujuanRequest permintaan) PeminjamanResponse
            +tolak(String id) PeminjamanResponse
            +batalkan(String id, LocalDateTime waktuBatal) PembatalanResponse
            +pinjam(String id) PeminjamanResponse
            +kembalikan(String id, KembalikanRequest permintaan) PengembalianResponse
        }
        class PeminjamanController {
            -PeminjamanService service
            +ajukan(AjukanPeminjamanRequest permintaan) ResponseEntity~PeminjamanResponse~
            +semua() List~PeminjamanResponse~
            +cari(String id) PeminjamanResponse
            +setujui(String id, PersetujuanRequest permintaan) PeminjamanResponse
            +tolak(String id) PeminjamanResponse
            +batalkan(String id, LocalDateTime waktuBatal) PembatalanResponse
            +pinjam(String id) PeminjamanResponse
            +kembalikan(String id, KembalikanRequest permintaan) PengembalianResponse
        }
        class PeminjamController {
            -PeminjamanService service
            +simpan(PeminjamRequest permintaan) ResponseEntity~Peminjam~
            +semua() List~Peminjam~
        }
    }

    namespace api_lain {
        class LaporanController {
            -AsetRepository asetRepository
            -PeminjamanRepository peminjamanRepository
            +asetPerJenis() Map~String, Long~
            +peminjamanPerPeriode(LocalDateTime dari, LocalDateTime sampai) LaporanPeriodeResponse
        }
        class GlobalExceptionHandler {
            +tanganiValidasi(MethodArgumentNotValidException e) ResponseEntity~KesalahanApi~
            +tanganiArgumenTidakValid(IllegalArgumentException e) ResponseEntity~KesalahanApi~
            +tanganiTidakDitemukan(RuntimeException e) ResponseEntity~KesalahanApi~
            +tanganiKonflik(RuntimeException e) ResponseEntity~KesalahanApi~
            +tanganiDataAkses(DataAksesException e) ResponseEntity~KesalahanApi~
        }
        class Halaman~T~ {
            <<record>>
            +List~T~ isi
            +int halaman
            +int ukuran
            +long total
            +dari(List~T~ semuaData, int halaman, int ukuran)$ Halaman~T~
        }
    }

    Aset ..|> DapatDipinjam
    Ruang --|> Aset
    Laptop --|> Aset
    AlatLab --|> Aset

    Aset "1" --> "1" StatusAset
    Aset "1" --> "1" Kondisi
    AlatLab "1" --> "1" TingkatRisiko
    Aset ..> Varian

    DendaFlat ..|> AturanDenda
    DendaProgresif ..|> AturanDenda
    LayananDenda "1" --> "1" AturanDenda

    Peminjaman "0..*" --> "1" Peminjam
    Peminjaman "0..*" --> "1" Aset
    Peminjaman "1" --> "1" StatusPeminjaman
    JadwalPeminjaman "1" o-- "0..*" Peminjaman

    JdbcAsetDAO ..|> AsetDAO
    JdbcPeminjamanDAO ..|> PeminjamanDAO
    JdbcPeminjamanDAO "1" --> "1" AsetDAO

    InMemoryAsetRepository ..|> AsetRepository
    JdbcAsetRepository ..|> AsetRepository
    JdbcAsetRepository "1" --> "1" JdbcAsetDAO : membungkus
    AsetService "1" --> "1" AsetRepository
    AsetService ..> AsetFactory
    AsetController "1" --> "1" AsetService

    InMemoryPeminjamanRepository ..|> PeminjamanRepository
    JdbcPeminjamanRepository ..|> PeminjamanRepository
    JdbcPeminjamanRepository "1" --> "1" JdbcPeminjamanDAO : membungkus
    PeminjamanService "1" --> "1" PeminjamanRepository
    PeminjamanService "1" --> "1" AsetRepository
    PeminjamanService ..> JadwalPeminjaman
    PeminjamanService ..> LayananDenda
    PeminjamanController "1" --> "1" PeminjamanService
    PeminjamController "1" --> "1" PeminjamanService

    LaporanController "1" --> "1" AsetRepository
    LaporanController "1" --> "1" PeminjamanRepository
```

## Pemetaan Paket Lengkap

| Namespace pada Diagram | Paket Java Lengkap |
|---|---|
| `kontrak` | `id.ac.upb.asetpinjam.kontrak` |
| `model` | `id.ac.upb.asetpinjam.model` |
| `denda` | `id.ac.upb.asetpinjam.denda` |
| `jadwal` | `id.ac.upb.asetpinjam.jadwal` |
| `config` | `id.ac.upb.asetpinjam.config` |
| `factory` | `id.ac.upb.asetpinjam.factory` |
| `dao` | `id.ac.upb.asetpinjam.dao` |
| `api_aset` | `id.ac.upb.asetpinjam.api.aset` |
| `api_peminjaman` | `id.ac.upb.asetpinjam.api.peminjaman` |
| `api_lain` | `id.ac.upb.asetpinjam.api.{laporan,error,common}` |
