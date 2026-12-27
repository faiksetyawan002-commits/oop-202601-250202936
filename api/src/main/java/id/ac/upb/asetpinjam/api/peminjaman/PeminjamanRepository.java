package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.util.List;
import java.util.Optional;

/** Kontrak penyimpanan peminjaman dan peminjam untuk lapisan API. */
public interface PeminjamanRepository {

    void simpan(Peminjaman peminjaman);

    Optional<Peminjaman> cariById(String id);

    List<Peminjaman> semua();

    boolean perbaruiStatus(String id, StatusPeminjaman status);

    Optional<Peminjam> cariPeminjamById(String id);

    List<Peminjam> semuaPeminjam();

    void simpanPeminjam(Peminjam peminjam);
}
