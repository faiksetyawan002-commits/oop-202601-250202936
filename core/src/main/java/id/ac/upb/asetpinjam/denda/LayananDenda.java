package id.ac.upb.asetpinjam.denda;

import id.ac.upb.asetpinjam.kontrak.AturanDenda;
import id.ac.upb.asetpinjam.model.Aset;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Minggu 10: konteks pola Strategy. Aturan denda DISUNTIKKAN lewat konstruktor
 * (bukan dibuat di dalam kelas ini), sehingga bisa diganti tanpa mengubah kelas ini.
 */
public class LayananDenda {

    private static final long DETIK_PER_HARI = 24L * 60L * 60L;

    private final AturanDenda aturan;

    public LayananDenda(AturanDenda aturan) {
        if (aturan == null) {
            throw new IllegalArgumentException("Aturan denda tidak boleh null");
        }
        this.aturan = aturan;
    }

    public long hitung(Aset aset, int hariTerlambat) {
        if (aset == null) {
            throw new IllegalArgumentException("Aset tidak boleh null");
        }
        return aturan.hitung(aset, hariTerlambat);
    }

    /**
     * Menghitung hari keterlambatan dari waktu jatuh tempo {@code selesai} hingga {@code waktuKembali}
     * dengan pembulatan ke atas per blok 24 jam penuh (asumsi A-03).
     */
    public static int hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali) {
        if (selesai == null || waktuKembali == null) {
            throw new IllegalArgumentException("Waktu selesai dan waktu kembali tidak boleh null");
        }
        if (!waktuKembali.isAfter(selesai)) {
            return 0;
        }
        long detikTerlambat = Duration.between(selesai, waktuKembali).getSeconds();
        return (int) Math.ceil((double) detikTerlambat / DETIK_PER_HARI);
    }
}
