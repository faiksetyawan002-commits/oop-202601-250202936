package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Kondisi;

/** Bentuk JSON hasil pengembalian beserta perhitungan denda dan kondisi aset. */
public record PengembalianResponse(
        PeminjamanResponse peminjaman,
        int hariTerlambat,
        long denda,
        String aturanDenda,
        Kondisi kondisiAkhir,
        boolean perluGantiRugi) {
}
