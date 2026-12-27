package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.model.Aset;
import java.util.List;
import java.util.Optional;

/** Kontrak penyimpanan aset untuk lapisan API. */
public interface AsetRepository {

    void simpan(Aset aset);

    Optional<Aset> cariByKode(String kode);

    List<Aset> semua();

    default void perbarui(Aset aset) {
        simpan(aset);
    }

    /** True jika ada yang terhapus. */
    boolean hapus(String kode);
}
