package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.model.Aset;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Implementasi JDBC untuk {@link AsetRepository} pada profil {@code jdbc},
 * mendelegasikan seluruh operasi SQL ke {@link JdbcAsetDAO} di modul core.
 */
@Repository
@Profile("jdbc")
@Primary
public class JdbcAsetRepository implements AsetRepository {

    private final JdbcAsetDAO dao;

    public JdbcAsetRepository() {
        this.dao = new JdbcAsetDAO(Koneksi::baru);
    }

    @Override
    public void simpan(Aset aset) {
        dao.simpan(aset);
    }

    @Override
    public Optional<Aset> cariByKode(String kode) {
        return dao.cariByKode(kode);
    }

    @Override
    public List<Aset> semua() {
        return dao.semua();
    }

    @Override
    public void perbarui(Aset aset) {
        dao.perbarui(aset);
    }

    @Override
    public boolean hapus(String kode) {
        return dao.hapus(kode);
    }
}
