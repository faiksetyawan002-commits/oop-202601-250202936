package id.ac.upb.asetpinjam.api.laporan;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanRepository;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanResponse;
import id.ac.upb.asetpinjam.model.Peminjaman;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Minggu 13-14: laporan memakai stream (aset per jenis dan peminjaman per periode). */
@RestController
@RequestMapping("/api/laporan")
public class LaporanController {

    private final AsetRepository asetRepository;
    private final PeminjamanRepository peminjamanRepository;

    public LaporanController(AsetRepository asetRepository, PeminjamanRepository peminjamanRepository) {
        this.asetRepository = asetRepository;
        this.peminjamanRepository = peminjamanRepository;
    }

    /**
     * Jumlah aset per jenis, mis. {"RUANG":2,"LAPTOP":1}. Jenis yang belum punya aset
     * tidak muncul. Menggunakan stream dengan Collectors.groupingBy dan counting.
     */
    @GetMapping("/aset-per-jenis")
    public Map<String, Long> asetPerJenis() {
        return asetRepository.semua().stream()
                .collect(Collectors.groupingBy(aset -> aset.getJenis().name(), Collectors.counting()));
    }

    /**
     * Laporan peminjaman dalam rentang periode [dari, sampai] beserta ringkasan per jenis aset
     * dan per status (FR-7). Parameter opsional; bila dikosongkan menampilkan seluruh peminjaman.
     */
    @GetMapping("/peminjaman-per-periode")
    public LaporanPeriodeResponse peminjamanPerPeriode(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dari,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime sampai) {
        if (dari != null && sampai != null && sampai.isBefore(dari)) {
            throw new IllegalArgumentException("Parameter 'sampai' tidak boleh sebelum 'dari'");
        }

        List<Peminjaman> terfilter = peminjamanRepository.semua().stream()
                .filter(p -> dari == null || !p.getSelesai().isBefore(dari))
                .filter(p -> sampai == null || !p.getMulai().isAfter(sampai))
                .toList();

        Map<String, Long> perJenis = terfilter.stream()
                .collect(Collectors.groupingBy(p -> p.getAset().getJenis().name(), Collectors.counting()));
        Map<String, Long> perStatus = terfilter.stream()
                .collect(Collectors.groupingBy(p -> p.getStatus().name(), Collectors.counting()));
        List<PeminjamanResponse> daftar = terfilter.stream()
                .map(PeminjamanResponse::dari)
                .toList();

        return new LaporanPeriodeResponse(daftar.size(), perJenis, perStatus, daftar);
    }
}
