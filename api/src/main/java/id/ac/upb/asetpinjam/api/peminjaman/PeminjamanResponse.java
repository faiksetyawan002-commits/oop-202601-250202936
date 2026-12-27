package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;

/** Bentuk JSON respons untuk data peminjaman. */
public record PeminjamanResponse(
        String id,
        String peminjamId,
        String peminjamNama,
        String asetKode,
        JenisAset jenisAset,
        LocalDateTime mulai,
        LocalDateTime selesai,
        StatusPeminjaman status) {

    public static PeminjamanResponse dari(Peminjaman p) {
        return new PeminjamanResponse(
                p.getId(),
                p.getPeminjam().id(),
                p.getPeminjam().nama(),
                p.getAset().getKode(),
                p.getAset().getJenis(),
                p.getMulai(),
                p.getSelesai(),
                p.getStatus());
    }
}
