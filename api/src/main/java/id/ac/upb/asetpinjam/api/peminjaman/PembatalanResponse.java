package id.ac.upb.asetpinjam.api.peminjaman;

/** Bentuk JSON hasil pembatalan beserta penanda pembatalan mendadak (< 1 jam sebelum mulai). */
public record PembatalanResponse(
        PeminjamanResponse peminjaman,
        boolean pembatalanMendadak,
        long dendaPembatalan) {
}
