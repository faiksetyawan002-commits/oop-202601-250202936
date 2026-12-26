package id.ac.upb.asetpinjam.api.common;

import java.util.List;

/**
 * Pembungkus generik untuk hasil daftar berhalaman (pagination) yang type-safe
 * dan dapat dipakai ulang untuk berbagai tipe data respons API.
 */
public record Halaman<T>(List<T> isi, int halaman, int ukuran, long total) {

    public Halaman {
        if (isi == null) {
            throw new IllegalArgumentException("isi halaman tidak boleh null");
        }
        if (halaman < 0) {
            throw new IllegalArgumentException("nomor halaman tidak boleh negatif");
        }
        if (ukuran <= 0) {
            throw new IllegalArgumentException("ukuran halaman harus lebih dari 0");
        }
        if (total < 0) {
            throw new IllegalArgumentException("total data tidak boleh negatif");
        }
        isi = List.copyOf(isi);
    }

    public static <T> Halaman<T> dari(List<T> semuaData, int halaman, int ukuran) {
        if (semuaData == null) {
            throw new IllegalArgumentException("daftar data tidak boleh null");
        }
        if (halaman < 0 || ukuran <= 0) {
            throw new IllegalArgumentException("halaman harus >= 0 dan ukuran harus > 0");
        }
        long mulai = (long) halaman * ukuran;
        if (mulai >= semuaData.size()) {
            return new Halaman<>(List.of(), halaman, ukuran, semuaData.size());
        }
        int indeksAwal = (int) mulai;
        int indeksAkhir = Math.min(indeksAwal + ukuran, semuaData.size());
        return new Halaman<>(semuaData.subList(indeksAwal, indeksAkhir), halaman, ukuran, semuaData.size());
    }
}
