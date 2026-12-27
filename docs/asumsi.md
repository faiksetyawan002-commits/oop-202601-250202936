# Asumsi dan Keputusan Desain

Isi bagian ini sendiri. Satu entri per keputusan. Dinilai dari kejelasan alasan dan konsistensi dengan kode dan tes Anda,
bukan dari jawaban "benar".

Format tiap entri:

```
## A-NN: judul singkat
- Pertanyaan: ...
- Keputusan: ...
- Alasan: ...
- Dampak ke kode: ... (kelas/metode)
- Tes yang membuktikan: ... (nama tes di folder mahasiswa/)
```

## Aturan ambigu dari docs/aturan-bisnis.md

Salin setiap pertanyaan ambigu (nomor 1 sampai 7) ke sini dan jawab. Contoh:

## A-01: batas waktu bentrok
- Pertanyaan: 09:00-11:00 dan 11:00-13:00 pada aset yang sama bentrok atau tidak?
- Keputusan: Tidak bentrok. Rentang waktu peminjaman diperlakukan sebagai interval setengah terbuka `[mulai, selesai)`, sehingga dua peminjaman hanya bentrok bila `baru.mulai < ada.selesai` dan `ada.mulai < baru.selesai`.
- Alasan: Peminjaman pertama berakhir tepat pukul 11:00 dan peminjaman kedua baru dimulai pukul 11:00, sehingga tidak ada irisan waktu penggunaan aset dan jadwal berurutan (*back-to-back*) dimungkinkan.
- Dampak ke kode: `JadwalPeminjaman.bentrok(Peminjaman)` pada `id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman`.
- Tes yang membuktikan: `BatasBentrokTest.selesaiSamaDenganMulai`, `BatasBentrokTest.mulaiSamaDenganSelesaiTerbalik`, `BatasBentrokTest.rentangSamaPersisBentrok`.

## A-03: pembulatan keterlambatan per jam atau menit (Aturan #2)
- Pertanyaan: Bagaimana denda dihitung bila terlambat 1 menit atau 25 jam? (Sistem hanya mengenal hari bulat pada `hitungDenda`.)
- Keputusan: Keterlambatan dibulatkan ke atas per blok 24 jam penuh (`Math.ceil(detikTerlambat / 86400.0)`), sedangkan bila kembali sebelum atau tepat pada waktu selesai dihitung `0` hari. Dengan demikian terlambat 1 menit dihitung `1` hari, dan terlambat 25 jam dihitung `2` hari.
- Alasan: Keterlambatan sekecil apa pun berpotensi mengganggu jadwal peminjam berikutnya pada hari yang sama dan menjaga kontrak `hitungDenda(int hariTerlambat)` yang menerima bilangan bulat.
- Dampak ke kode: `LayananDenda.hitungHariTerlambat(LocalDateTime, LocalDateTime)` di `core` dan pemanggilannya di `PeminjamanService.kembalikan(...)` di `api`.
- Tes yang membuktikan: `AturanAmbiguLengkapTest.terlambatSatuMenitDanDuaPuluhLimaJamDibulatkanKeAtas`, `Minggu14PeminjamanApiTest.kembalikanTerlambatMenghitungDendaFlatDanProgresif`.

## A-04: peminjam yang sama meminjam aset yang sama dua kali di hari yang sama (Aturan #3)
- Pertanyaan: Bolehkah satu peminjam meminjam aset yang sama dua kali pada hari yang sama?
- Keputusan: Diperbolehkan selama rentang waktunya tidak tumpang tindih menurut **A-01** (`[mulai, selesai)`), serta kuota laptop dan batas durasi ruang tetap terpenuhi.
- Alasan: Peminjam sering membutuhkan ruang atau peralatan yang sama untuk sesi terpisah (misalnya pagi dan sore) tanpa harus mengunci slot jeda di antara keduanya.
- Dampak ke kode: `JadwalPeminjaman.bentrok(Peminjaman)` dan `JadwalPeminjaman.ajukan(Peminjaman)` hanya mengecek irisan waktu per aset tanpa membatasi jumlah peminjaman per hari per peminjam.
- Tes yang membuktikan: `AturanAmbiguLengkapTest.peminjamSamaBolehMeminjamAsetSamaDuaKaliDiHariSama`.

## A-06: penanggung biaya saat kondisi aset memburuk tanpa saksi (Aturan #4)
- Pertanyaan: Siapa menanggung biaya bila kondisi aset saat kembali lebih buruk dan tidak ada saksi?
- Keputusan: Peminjam terakhir dinyatakan sebagai penanggung jawab biaya perbaikan (`perluGantiRugi = true` pada respons pengembalian). Kondisi aset pada sistem langsung diperbarui ke kondisi terbaru saat pengembalian; bila menjadi `RUSAK_BERAT`, status aset otomatis diubah menjadi `RUSAK` sehingga tidak dapat dipinjam lagi.
- Alasan: Aset berada dalam penguasaan peminjam sejak serah terima hingga dikembalikan ke petugas, sehingga peminjam bertanggung jawab atas integritas kondisi aset selama masa pinjam.
- Dampak ke kode: `PeminjamanService.kembalikan(...)` membandingkan `kondisiAkhir.ordinal() > kondisiSebelum.ordinal()`, memperbarui status/kondisi aset, dan menandai `perluGantiRugi` di `PengembalianResponse`.
- Tes yang membuktikan: `AturanAmbiguLengkapTest.asetRusakBeratSaatKembaliTidakBisaDipinjamLagi`, `Minggu14PeminjamanApiTest.pengembalianKondisiMemburukMenandaiGantiRugiDanStatusRusak`.

## A-08: pengajuan yang sudah disetujui saat aset rusak sebelum serah terima (Aturan #5)
- Pertanyaan: Apa yang terjadi pada pengajuan yang sudah disetujui (`DISETUJUI`) bila aset dinyatakan rusak sebelum serah terima?
- Keputusan: Saat serah terima (`pinjam`), sistem mengecek ulang `aset.bisaDipinjam()`. Jika aset sudah berstatus `RUSAK` atau kondisinya `RUSAK_BERAT`, serah terima ditolak (melempar `IllegalArgumentException` -> HTTP `400`) dan pengajuan tersebut dapat dibatalkan (`DISETUJUI -> DIBATALKAN`) agar slot jadwal terbebas.
- Alasan: Mencegah aset rusak diserahkan ke peminjam meskipun persetujuan sudah terbit sebelumnya (aturan pasti #2) sekaligus menjaga perubahan state bersifat eksplisit.
- Dampak ke kode: `PeminjamanService.pinjam(String)` dan `PeminjamanService.batalkan(...)`.
- Tes yang membuktikan: `AturanAmbiguLengkapTest.asetRusakSebelumSerahTerimaTidakLayakDipinjamDanBisaDibatalkan`, `Minggu14PeminjamanApiTest.serahTerimaDitolakJikaAsetRusakSetelahDisetujui`.

## A-09: pembatalan mendadak dan transisi DIAJUKAN ke DIBATALKAN (Aturan #6)
- Pertanyaan: Apakah pembatalan mendadak (kurang dari 1 jam sebelum mulai) dikenai sanksi? Bolehkah `DIAJUKAN` langsung `DIBATALKAN`?
- Keputusan:
  1. `DIAJUKAN` **tidak boleh** langsung `DIBATALKAN` sesuai mesin status pasti `Peminjaman.TRANSISI_SAH` (`DIAJUKAN` hanya bisa ke `DISETUJUI` atau `DITOLAK`; mencoba langsung membatalkan melempar `StatusTidakSahException` -> HTTP `409`).
  2. Pembatalan peminjaman `DISETUJUI` yang dilakukan kurang dari 1 jam sebelum waktu `mulai` (`waktuBatal.isAfter(mulai.minusHours(1))`) **tetap diizinkan** tanpa denda uang (`dendaPembatalan = 0`), namun ditandai sebagai `pembatalanMendadak = true` sebagai catatan kedisiplinan.
- Alasan: Mematuhi aturan transisi status pasti di `docs/aturan-bisnis.md` butir 6 sambil tetap membolehkan pembatalan kondisi darurat sebelum serah terima.
- Dampak ke kode: `Peminjaman.ubahStatus(StatusPeminjaman.DIBATALKAN)` pada `core` dan `PeminjamanService.batalkan(String, LocalDateTime)` pada `api`.
- Tes yang membuktikan: `AturanAmbiguLengkapTest.diajukanTidakBolehLangsungDibatalkanTetapiDisetujuiBoleh`, `Minggu14PeminjamanApiTest.pembatalanMendadakDanLaranganBatalDariDiajukan`.

## A-07: status peminjaman pada jadwal dan kuota laptop (Aturan #7)
- Pertanyaan: Apakah peminjaman berstatus `DITOLAK` atau `DIBATALKAN` (serta `DIKEMBALIKAN`) masih menempati jadwal? Apakah `DIAJUKAN` dihitung dalam kuota laptop?
- Keputusan:
  1. Peminjaman dengan status `DITOLAK`, `DIBATALKAN`, dan `DIKEMBALIKAN` tidak menempati jadwal saat memeriksa bentrok, sedangkan `DIAJUKAN`, `DISETUJUI`, `DIPINJAM`, dan `TERLAMBAT` tetap menempati jadwal.
  2. Status `DIAJUKAN` **tidak** dihitung ke dalam kuota laptop. Kuota laptop hanya menghitung peminjaman berstatus `DISETUJUI` atau `DIPINJAM` milik peminjam yang sama.
- Alasan: Pengajuan yang ditolak, dibatalkan, atau sudah dikembalikan harus membebaskan slot waktu agar dapat digunakan lagi. Sementara itu, status `DIAJUKAN` belum mendapatkan persetujuan petugas sehingga belum dianggap sebagai laptop yang sedang dipegang oleh peminjam (selaras dengan aturan pada Minggu 9).
- Dampak ke kode: `JadwalPeminjaman.bentrok(Peminjaman)` (memakai `STATUS_TIDAK_MENEMPATI_JADWAL`) dan `JadwalPeminjaman.ajukan(Peminjaman)` (memakai `STATUS_AKTIF_KUOTA`).
- Tes yang membuktikan: `BatasBentrokTest.statusDitolakDibatalkanDanDikembalikanTidakMenghalangiJadwal`, `PengajuanDanKuotaTest.pengajuanBerstatusDiajukanTidakDihitungDalamKuotaLaptop`, `PengajuanDanKuotaTest.peminjamanDipinjamJugaDihitungDalamKuotaLaptop`, `PengajuanDanKuotaTest.peminjamanDitolakDibatalkanDikembalikanTidakMenghitungKuotaDanTidakMenempatiJadwal`.

## Asumsi lain

Tambahkan di sini keputusan lain yang Anda ambil: rumus denda progresif, perubahan skema database, format error API, dan seterusnya.

## A-02: normalisasi kode dan nama aset
- Pertanyaan: Apakah kode dan nama dinormalisasi (trim, huruf besar)?
- Keputusan: Kode dan nama divalidasi tidak boleh null atau kosong (termasuk hanya spasi/whitespace dengan `.trim().isEmpty()`), namun nilai aslinya disimpan tanpa normalisasi huruf besar atau pemotongan karakter.
- Alasan: Menjaga integritas representasi data sesuai input asli pemanggil tanpa membuat asumsi format casing atau penomoran instansi.
- Dampak ke kode: Konstruktor `Aset(String, String)` dan metode `setNama(String)` pada `id.ac.upb.asetpinjam.model.Aset`.
- Tes yang membuktikan: `Minggu02AsetTest.menyimpanKodeDanNamaDenganNilaiAwal`, `Minggu02AsetTest.kodeKosongDitolak`, `Minggu02AsetTest.namaKosongDitolak`.

## A-05: rumus denda progresif
- Pertanyaan: Bagaimana denda progresif dihitung dibandingkan denda flat?
- Keputusan: Hari ke-0 sampai ke-7 memakai denda flat. Mulai hari ke-8, denda = denda flat + `(hari terlambat - 7) x denda satu hari aset tersebut`. Dengan begitu tarif harian menjadi dua kali lipat setelah minggu pertama.
- Alasan: Rumus ini sederhana, selalu tidak lebih murah dari denda flat, tidak pernah turun ketika hari bertambah, dan pada hari ke-30 pasti lebih mahal dari denda flat untuk semua jenis aset.
- Dampak ke kode: `DendaFlat.hitung` dan `DendaProgresif.hitung`.
- Tes yang membuktikan: `Minggu05AbstraksiTest.dendaFlatSamaDenganHitungDendaAset`, `Minggu05AbstraksiTest.dendaProgresifMemenuhiSyaratMinimal`.

## A-10: persetujuan sesuai jenis aset dan isolasi profil `jdbc`
- Pertanyaan: Bagaimana pembedaan persetujuan tiap jenis aset (FR-4) dan bagaimana cara mengaktifkan repository JDBC tanpa merusak tes in-memory Minggu 12–13?
- Keputusan:
  1. Untuk `ALAT_LAB` dengan `TingkatRisiko.TINGGI`, persetujuan mewajibkan `konfirmasiRisikoTinggi = true` pada payload `PersetujuanRequest`; untuk `LAPTOP`, kuota aktif (`DISETUJUI`/`DIPINJAM`) dicek ulang pada saat disetujui; untuk `RUANG`, batas durasi `Varian.aktif().batasDurasiJam` (`6` jam untuk NIM akhiran `6`) divalidasi sejak pengajuan.
  2. `JdbcAsetRepository` dan `JdbcPeminjamanRepository` diberi `@Profile("jdbc")` + `@Primary`, sehingga tes Minggu 12–13 tetap berjalan bersih dengan `InMemory*Repository`, sedangkan produksi/Docker (`SPRING_PROFILES_ACTIVE=jdbc`) dan tes integrasi `@ActiveProfiles("jdbc")` memakai PostgreSQL lewat DAO di `core`.
  3. Skema `sql/schema.sql` tidak diubah (tetap kompatibel dengan `Minggu11DaoTest` dan CI); metode tambahan `semua()`, `cariPeminjam(String)`, `semuaPeminjam()`, dan `simpanPeminjam(Peminjam)` ditambahkan di `JdbcPeminjamanDAO`.
- Alasan: Menjaga *backward compatibility* seluruh tes sebelumnya sekaligus memenuhi arsitektur lapis `Controller -> Service -> Repository -> DAO -> PostgreSQL`.
- Dampak ke kode: `JdbcAsetRepository`, `JdbcPeminjamanRepository`, `PeminjamanService`, `JdbcPeminjamanDAO`, `docker-compose.yml`.
- Tes yang membuktikan: `Minggu14PeminjamanApiTest`, `Minggu14JdbcIntegrasiTest`.
