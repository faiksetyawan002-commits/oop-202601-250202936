# Sequence Diagram — Pengajuan Peminjaman Aset (Integrasi End-to-End)

Diagram ini memodelkan alur pengajuan peminjaman dari permintaan HTTP (`PeminjamanController`) hingga persistensi PostgreSQL (`JdbcPeminjamanRepository` / `JdbcPeminjamanDAO`), termasuk pemisahan skenario **bentrok/kuota** dan skenario **sukses** dengan fragmen `alt`.

## Sumber Diagram

Berkas sumber Mermaid mentah: [`sequence-peminjaman.mmd`](./sequence-peminjaman.mmd).

```mermaid
sequenceDiagram
    autonumber
    actor Klien as Klien / Swagger UI
    participant Ctrl as PeminjamanController
    participant Svc as PeminjamanService
    participant AsetRepo as AsetRepository (JDBC)
    participant PinjamRepo as PeminjamanRepository (JDBC)
    participant Jadwal as JadwalPeminjaman
    participant Advice as GlobalExceptionHandler

    Klien->>Ctrl: POST /api/peminjaman (AjukanPeminjamanRequest)
    activate Ctrl
    Ctrl->>Svc: ajukan(permintaan)
    activate Svc

    Svc->>AsetRepo: cariByKode(asetKode)
    activate AsetRepo
    AsetRepo-->>Svc: Optional<Aset>
    deactivate AsetRepo

    Svc->>PinjamRepo: cariPeminjamById(peminjamId)
    activate PinjamRepo
    PinjamRepo-->>Svc: Optional<Peminjam>
    deactivate PinjamRepo

    Note over Svc: Cek aset.bisaDipinjam() & batasDurasiJam jika RUANG

    Svc->>PinjamRepo: semua()
    activate PinjamRepo
    PinjamRepo-->>Svc: List<Peminjaman>
    deactivate PinjamRepo

    Svc->>Jadwal: ajukan(baru)
    activate Jadwal
    Jadwal->>Jadwal: bentrok(baru)

    alt bentrok == true atau kuota laptop habis
        Jadwal--xSvc: throw PeminjamanBentrokException / KuotaHabisException
        deactivate Jadwal
        Svc--xCtrl: propagate exception
        Ctrl--xAdvice: tanganiKonflik(e)
        Advice-->>Klien: HTTP 409 KesalahanApi
    else tidak bentrok & kuota cukup
        Note over Jadwal: tambah(baru) ke jadwal sementara
        Svc->>PinjamRepo: simpan(baru)
        activate PinjamRepo
        Note right of PinjamRepo: JdbcPeminjamanDAO INSERT via PreparedStatement
        PinjamRepo-->>Svc: tersimpan di PostgreSQL
        deactivate PinjamRepo
        Svc-->>Ctrl: PeminjamanResponse (status: DIAJUKAN)
        Ctrl-->>Klien: HTTP 201 Created + JSON PeminjamanResponse
    end

    deactivate Svc
    deactivate Ctrl
```

## Penjelasan Skenario

1. **Penerimaan & Validasi Awal (`1–6`)**:
   - `PeminjamanController` memvalidasi payload `@Valid AjukanPeminjamanRequest` lalu meneruskannya ke `PeminjamanService.ajukan(...)`.
   - `PeminjamanService` memuat aset dan peminjam dari repository, memeriksa `aset.bisaDipinjam()`, serta memvalidasi batas durasi ruang (`Varian.aktif().batasDurasiJam`).
2. **Pemeriksaan Jadwal & Kuota (`7–10`)**:
   - `PeminjamanService` memuat seluruh peminjaman dari `PeminjamanRepository` ke `JadwalPeminjaman` dan memanggil `jadwal.ajukan(baru)`.
3. **Skenario Konflik (`alt`)**:
   - Bila jadwal bentrok atau kuota laptop aktif habis, `JadwalPeminjaman` melempar `PeminjamanBentrokException` atau `KuotaHabisException` yang dipetakan oleh `GlobalExceptionHandler` menjadi HTTP `409 Conflict` (`KesalahanApi`).
4. **Skenario Sukses (`else`)**:
   - Bila validasi lulus, `PeminjamanService` menyimpan objek ke `PeminjamanRepository` (`JdbcPeminjamanRepository` -> `JdbcPeminjamanDAO` pada profil `jdbc`) dan controller mengembalikan HTTP `201 Created`.
