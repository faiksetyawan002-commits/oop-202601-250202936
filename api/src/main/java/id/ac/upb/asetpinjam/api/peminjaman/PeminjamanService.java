package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.denda.DendaFlat;
import id.ac.upb.asetpinjam.denda.DendaProgresif;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.kontrak.AturanDenda;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import id.ac.upb.asetpinjam.model.TingkatRisiko;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Orkestrasi alur peminjaman aset (FR-2 s.d. FR-6): pengajuan, validasi bentrok/kuota/durasi,
 * persetujuan per jenis, serah terima, pengembalian, serta perhitungan denda via Strategy.
 */
@Service
public class PeminjamanService {

    private static final Set<StatusPeminjaman> STATUS_AKTIF_KUOTA =
            EnumSet.of(StatusPeminjaman.DISETUJUI, StatusPeminjaman.DIPINJAM);

    private final PeminjamanRepository peminjamanRepository;
    private final AsetRepository asetRepository;

    public PeminjamanService(PeminjamanRepository peminjamanRepository, AsetRepository asetRepository) {
        this.peminjamanRepository = peminjamanRepository;
        this.asetRepository = asetRepository;
    }

    public Peminjam daftarkanPeminjam(PeminjamRequest permintaan) {
        Peminjam peminjam = new Peminjam(permintaan.id(), permintaan.nama());
        peminjamanRepository.simpanPeminjam(peminjam);
        return peminjam;
    }

    public List<Peminjam> semuaPeminjam() {
        return peminjamanRepository.semuaPeminjam();
    }

    public PeminjamanResponse ajukan(AjukanPeminjamanRequest permintaan) {
        Aset aset = cariAset(permintaan.asetKode());
        if (!aset.bisaDipinjam()) {
            throw new IllegalArgumentException(
                    "Aset " + aset.getKode() + " sedang tidak layak dipinjam (status="
                            + aset.getStatus() + ", kondisi=" + aset.getKondisi() + ")");
        }

        Peminjam peminjam = peminjamanRepository.cariPeminjamById(permintaan.peminjamId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Peminjam dengan id " + permintaan.peminjamId() + " tidak ditemukan"));

        if (peminjamanRepository.cariById(permintaan.id()).isPresent()) {
            throw new PeminjamanSudahAdaException(permintaan.id());
        }

        Peminjaman baru = new Peminjaman(
                permintaan.id(), peminjam, aset, permintaan.mulai(), permintaan.selesai());

        validasiBatasDurasiRuang(aset, baru);

        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        for (Peminjaman ada : peminjamanRepository.semua()) {
            jadwal.tambah(ada);
        }
        jadwal.ajukan(baru);

        peminjamanRepository.simpan(baru);
        return PeminjamanResponse.dari(baru);
    }

    public PeminjamanResponse cari(String id) {
        return PeminjamanResponse.dari(cariEntitas(id));
    }

    public List<PeminjamanResponse> semua() {
        return peminjamanRepository.semua().stream()
                .map(PeminjamanResponse::dari)
                .toList();
    }

    public PeminjamanResponse setujui(String id, PersetujuanRequest permintaan) {
        Peminjaman p = cariEntitas(id);
        Aset aset = cariAset(p.getAset().getKode());
        if (!aset.bisaDipinjam()) {
            throw new IllegalArgumentException(
                    "Aset " + aset.getKode() + " tidak layak dipinjam saat persetujuan");
        }

        if (aset instanceof AlatLab alat && alat.getTingkatRisiko() == TingkatRisiko.TINGGI) {
            boolean dikonfirmasi = permintaan != null && Boolean.TRUE.equals(permintaan.konfirmasiRisikoTinggi());
            if (!dikonfirmasi) {
                throw new IllegalArgumentException(
                        "Persetujuan alat laboratorium berisiko TINGGI wajib konfirmasiRisikoTinggi=true");
            }
        }

        if (aset.getJenis() == JenisAset.LAPTOP) {
            int kuota = Varian.aktif().kuotaLaptop;
            long aktif = peminjamanRepository.semua().stream()
                    .filter(ada -> !ada.getId().equals(p.getId()))
                    .filter(ada -> ada.getPeminjam().id().equals(p.getPeminjam().id()))
                    .filter(ada -> ada.getAset().getJenis() == JenisAset.LAPTOP)
                    .filter(ada -> STATUS_AKTIF_KUOTA.contains(ada.getStatus()))
                    .count();
            if (aktif >= kuota) {
                throw new KuotaHabisException(p.getPeminjam().id(), kuota);
            }
        }

        p.ubahStatus(StatusPeminjaman.DISETUJUI);
        peminjamanRepository.perbaruiStatus(id, p.getStatus());
        return PeminjamanResponse.dari(p);
    }

    public PeminjamanResponse tolak(String id) {
        Peminjaman p = cariEntitas(id);
        p.ubahStatus(StatusPeminjaman.DITOLAK);
        peminjamanRepository.perbaruiStatus(id, p.getStatus());
        return PeminjamanResponse.dari(p);
    }

    public PembatalanResponse batalkan(String id, LocalDateTime waktuBatal) {
        Peminjaman p = cariEntitas(id);
        p.ubahStatus(StatusPeminjaman.DIBATALKAN);

        LocalDateTime efektifBatal = waktuBatal != null ? waktuBatal : LocalDateTime.now();
        boolean mendadak = efektifBatal.isAfter(p.getMulai().minusHours(1));
        peminjamanRepository.perbaruiStatus(id, p.getStatus());
        return new PembatalanResponse(PeminjamanResponse.dari(p), mendadak, 0L);
    }

    public PeminjamanResponse pinjam(String id) {
        Peminjaman p = cariEntitas(id);
        Aset aset = cariAset(p.getAset().getKode());
        if (!aset.bisaDipinjam()) {
            throw new IllegalArgumentException(
                    "Serah terima ditolak karena aset " + aset.getKode()
                            + " tidak layak dipinjam (status=" + aset.getStatus()
                            + ", kondisi=" + aset.getKondisi() + ")");
        }

        p.ubahStatus(StatusPeminjaman.DIPINJAM);
        aset.setStatus(StatusAset.DIPINJAM);
        asetRepository.perbarui(aset);
        peminjamanRepository.perbaruiStatus(id, p.getStatus());
        return PeminjamanResponse.dari(p);
    }

    public PengembalianResponse kembalikan(String id, KembalikanRequest permintaan) {
        Peminjaman p = cariEntitas(id);
        Aset aset = cariAset(p.getAset().getKode());

        LocalDateTime waktuKembali =
                (permintaan != null && permintaan.waktuKembali() != null)
                        ? permintaan.waktuKembali()
                        : LocalDateTime.now();
        Kondisi kondisiSebelum = aset.getKondisi();
        Kondisi kondisiAkhir =
                (permintaan != null && permintaan.kondisiKembali() != null)
                        ? permintaan.kondisiKembali()
                        : kondisiSebelum;

        String tipeDenda = normalisasiTipeDenda(permintaan != null ? permintaan.tipeDenda() : null);
        AturanDenda aturan = "PROGRESIF".equals(tipeDenda) ? new DendaProgresif() : new DendaFlat();

        int hariTerlambat = LayananDenda.hitungHariTerlambat(p.getSelesai(), waktuKembali);
        if (p.getStatus() == StatusPeminjaman.DIPINJAM && hariTerlambat > 0) {
            p.ubahStatus(StatusPeminjaman.TERLAMBAT);
        }
        p.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);

        long denda = new LayananDenda(aturan).hitung(aset, hariTerlambat);
        boolean perluGantiRugi = kondisiAkhir.ordinal() > kondisiSebelum.ordinal();

        aset.setKondisi(kondisiAkhir);
        aset.setStatus(kondisiAkhir == Kondisi.RUSAK_BERAT ? StatusAset.RUSAK : StatusAset.TERSEDIA);
        asetRepository.perbarui(aset);
        peminjamanRepository.perbaruiStatus(id, p.getStatus());

        return new PengembalianResponse(
                PeminjamanResponse.dari(p), hariTerlambat, denda, tipeDenda, kondisiAkhir, perluGantiRugi);
    }

    private Peminjaman cariEntitas(String id) {
        return peminjamanRepository.cariById(id)
                .orElseThrow(() -> new PeminjamanTidakDitemukanException(id));
    }

    private Aset cariAset(String kode) {
        return asetRepository.cariByKode(kode)
                .orElseThrow(() -> new AsetTidakDitemukanException(kode));
    }

    private static void validasiBatasDurasiRuang(Aset aset, Peminjaman peminjaman) {
        if (aset.getJenis() != JenisAset.RUANG) {
            return;
        }
        int batasJam = Varian.aktif().batasDurasiJam;
        long menit = Duration.between(peminjaman.getMulai(), peminjaman.getSelesai()).toMinutes();
        if (menit > batasJam * 60L) {
            throw new IllegalArgumentException(
                    "Durasi peminjaman ruang melebihi batas maksimal " + batasJam + " jam");
        }
    }

    private static String normalisasiTipeDenda(String tipe) {
        if (tipe == null || tipe.isBlank()) {
            return "FLAT";
        }
        String normal = tipe.trim().toUpperCase(Locale.ROOT);
        if (!"FLAT".equals(normal) && !"PROGRESIF".equals(normal)) {
            throw new IllegalArgumentException("Aturan denda tidak dikenal: " + tipe + " (pilih FLAT atau PROGRESIF)");
        }
        return normal;
    }
}
