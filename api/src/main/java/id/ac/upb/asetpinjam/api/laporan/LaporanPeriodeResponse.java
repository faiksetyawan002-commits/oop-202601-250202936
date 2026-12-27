package id.ac.upb.asetpinjam.api.laporan;

import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanResponse;
import java.util.List;
import java.util.Map;

/** Ringkasan laporan peminjaman per periode dan per jenis aset (FR-7). */
public record LaporanPeriodeResponse(
        int totalPeminjaman,
        Map<String, Long> perJenisAset,
        Map<String, Long> perStatus,
        List<PeminjamanResponse> daftar) {
}
