# Laporan Singkat Minggu 10: Design Pattern dan Testing

## 1. Tujuan dan Ruang Lingkup
Pada Minggu 10, tujuan praktikum adalah menerapkan pola desain **Factory** dan **Strategy** pada modul `core` serta menulis unit test mandiri untuk memverifikasi keputusan aturan bisnis dan asumsi desain. Ruang lingkup pekerjaan meliputi:
- Implementasi method statis `AsetFactory.buat(...)` pada `core/src/main/java/id/ac/upb/asetpinjam/factory/AsetFactory.java`.
- Implementasi konstruktor dan method `hitung(...)` pada `core/src/main/java/id/ac/upb/asetpinjam/denda/LayananDenda.java` dengan *constructor injection* antarmuka `AturanDenda`.
- Penambahan unit test mandiri pada folder `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/` (`PolaDesainDanAsumsiTest.java`, melengkapi `BatasBentrokTest.java` dan `PengajuanDanKuotaTest.java` hingga berjumlah 14 `@Test` buatan sendiri).
- Penyusunan catatan refleksi praktikum di `catatan/minggu-10.md`.

---

## 2. Desain
### A. Pola Factory (`AsetFactory`)
`AsetFactory.buat(JenisAset, String, String, String...)` menjadi satu pintu pembuatan objek `Aset` (`Ruang`, `Laptop`, dan `AlatLab`). Penggunaan `switch` atas `JenisAset` dipadukan dengan helper terpisah (`buatRuang`, `buatLaptop`, `buatAlatLab`) membuat validasi jumlah atribut, parsing bilangan bulat (`Integer.parseInt`), dan parsing enum (`TingkatRisiko.valueOf`) terpusat serta seragam melempar `IllegalArgumentException` jika masukan tidak valid.

### B. Pola Strategy (`LayananDenda`)
`LayananDenda` bertindak sebagai *context* dalam pola **Strategy** dengan menyimpan referensi `private final AturanDenda aturan` yang disuntikkan lewat konstruktor (menolak `null` dengan `IllegalArgumentException`). Dengan desain ini, pergantian strategi antara `DendaFlat`, `DendaProgresif`, maupun strategi tiruan (*lambda/stub*) pada pengujian tidak memerlukan perubahan apa pun pada `LayananDenda` (**OCP** dan **DIP**).

### C. Tes yang Dianggap Paling Penting dan Alasannya
Dari seluruh tes buatan sendiri di `mahasiswa/`, tes berikut dianggap paling penting dalam mengawal aturan bisnis:
1. **Tes batas waktu bentrok (`BatasBentrokTest.selesaiSamaDenganMulai`, `mulaiSamaDenganSelesaiTerbalik`)**: Batas pukul 11:00 antara dua jadwal `09:00–11:00` dan `11:00–13:00` adalah titik rawan kesalahan off-by-one (`<=` vs `<`). Tes ini memastikan interval `[mulai, selesai)` konsisten di kedua arah urutan pengajuan.
2. **Tes status non-aktif dan kuota `DIAJUKAN` (`PengajuanDanKuotaTest.pengajuanBerstatusDiajukanTidakDihitungDalamKuotaLaptop`, `peminjamanDitolakDibatalkanDikembalikanTidakMenghitungKuotaDanTidakMenempatiJadwal`)**: Memastikan slot yang ditolak/dibatalkan/dikembalikan benar-benar bebas dipakai ulang dan kuota laptop hanya dihitung dari status aktif (`DISETUJUI` dan `DIPINJAM`), serta memastikan daftar jadwal tetap utuh saat `KuotaHabisException` dilempar.
3. **Tes asumsi denda progresif dan kelayakan aset (`PolaDesainDanAsumsiTest.dendaProgresifNaikSetelahHariKetujuhSesuaiAsumsi`, `asetRusakBeratAtauSedangDipinjamTidakBisaDipinjam`)**: Memastikan rumus bertahap denda progresif setelah hari ke-7 sesuai asumsi **A-05** serta memastikan kontrak kelayakan pinjam aset tidak meloloskan aset `RUSAK_BERAT` atau `DIPINJAM`.

---

## 3. Hasil
Seluruh kompilasi dan pengujian otomatis dari Minggu 1 hingga Minggu 10 (termasuk 14 tes di folder `mahasiswa/` dan 7 tes di `Minggu10PatternTest`) berjalan hijau dengan `mvn -B -ntp clean test "-Dgroups=week1 | week2 | week3 | week4 | week5 | week6 | week7 | week8 | week9 | week10"`:

```text
[INFO] Running id.ac.upb.asetpinjam.mahasiswa.BatasBentrokTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.mahasiswa.PengajuanDanKuotaTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.mahasiswa.PolaDesainDanAsumsiTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu01Test
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu02AsetTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu03HierarkiTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu04PolimorfismeTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu05AbstraksiTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu06DokumenTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu07JadwalTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu09ExceptionTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running id.ac.upb.asetpinjam.Minggu10PatternTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] Results:
[INFO] Tests run: 73, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

*(Tautan commit dapat ditambahkan setelah `git commit` dengan format `minggu-10: ...` dan `git push` dijalankan.)*

---

## 4. Keputusan dan Asumsi
- Seluruh pengujian pada folder `mahasiswa/` merujuk langsung pada keputusan desain di [`docs/asumsi.md`](asumsi.md): **A-01** (batas waktu bentrok `[mulai, selesai)`), **A-02** (validasi kode/nama tanpa normalisasi teks), **A-05** (rumus denda progresif bertahap setelah hari ke-7), dan **A-07** (status non-aktif pada jadwal dan `DIAJUKAN` tidak dihitung kuota).
- Pada `AsetFactory.buat`, input `tingkatRisiko` diterima secara *case-insensitive* (dengan `.trim().toUpperCase(Locale.ROOT)`) dan spasi di sekitar angka kapasitas dibersihkan sebelum parsing, sedangkan kode dan nama aset tetap diteruskan apa adanya sesuai keputusan **A-02**.

---

## 5. Kendala dan Solusi
1. **Penanganan kegagalan parsing pada `AsetFactory`**: `Integer.parseInt` melempar `NumberFormatException` sedangkan `TingkatRisiko.valueOf` dan elemen `null` berisiko melempar `NullPointerException` atau pesan kurang jelas. Solusinya adalah memeriksa `null` lebih awal dan membungkus kegagalan parsing ke `IllegalArgumentException` dengan pesan yang deskriptif.
2. **Menentukan cakupan kasus uji mandiri yang bernilai tinggi**: Alih-alih menulis banyak tes seragam, pengujian dibagi ke tiga kelas fokus (`BatasBentrokTest`, `PengajuanDanKuotaTest`, `PolaDesainDanAsumsiTest`) dengan pola *Arrange–Act–Assert* agar tiap aturan bisnis dan asumsi memiliki bukti uji yang jelas.

---

## 6. Refleksi
Manfaat testing yang paling terasa adalah munculnya rasa aman saat memperluas atau me-refactor kode (misalnya mengimplementasikan `AsetFactory` dan `LayananDenda` di atas model yang dibuat pada minggu 2–5) karena setiap regresi aturan bisnis langsung tertangkap dalam hitungan detik. Jika mengulang dari awal, saya akan menulis tes untuk setiap asumsi di `docs/asumsi.md` bersamaan saat kode fiturnya pertama kali dibuat, bukan menundanya ke minggu pengujian.
