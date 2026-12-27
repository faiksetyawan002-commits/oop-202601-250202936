package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcPeminjamanDAO;
import id.ac.upb.asetpinjam.dao.Koneksi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Implementasi JDBC untuk {@link PeminjamanRepository} pada profil {@code jdbc},
 * mendelegasikan akses PostgreSQL ke {@link JdbcPeminjamanDAO}.
 */
@Repository
@Profile("jdbc")
@Primary
public class JdbcPeminjamanRepository implements PeminjamanRepository {

    private final JdbcPeminjamanDAO dao;

    public JdbcPeminjamanRepository() {
        this.dao = new JdbcPeminjamanDAO(Koneksi::baru, new JdbcAsetDAO(Koneksi::baru));
    }

    @Override
    public void simpan(Peminjaman peminjaman) {
        dao.simpan(peminjaman);
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        return dao.cariById(id);
    }

    @Override
    public List<Peminjaman> semua() {
        return dao.semua();
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        return dao.perbaruiStatus(id, status);
    }

    @Override
    public Optional<Peminjam> cariPeminjamById(String id) {
        return dao.cariPeminjam(id);
    }

    @Override
    public List<Peminjam> semuaPeminjam() {
        return dao.semuaPeminjam();
    }

    @Override
    public void simpanPeminjam(Peminjam peminjam) {
        dao.simpanPeminjam(peminjam);
    }
}
