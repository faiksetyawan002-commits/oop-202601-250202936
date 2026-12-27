package id.ac.upb.asetpinjam.dao;

import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11 & 14. Aturan sama dengan JdbcAsetDAO. Aset dimuat lewat AsetDAO yang diberikan,
 * peminjam dari tabel peminjam lewat JOIN.
 */
public class JdbcPeminjamanDAO implements PeminjamanDAO {

    private static final String SQL_SIMPAN = """
            INSERT INTO peminjaman (id, peminjam_id, aset_kode, mulai, selesai, status)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String SQL_CARI_BY_ID = """
            SELECT p.id, p.peminjam_id, pm.nama AS peminjam_nama,
                   p.aset_kode, p.mulai, p.selesai, p.status
            FROM peminjaman p
            JOIN peminjam pm ON pm.id = p.peminjam_id
            WHERE p.id = ?
            """;

    private static final String SQL_SEMUA = """
            SELECT p.id, p.peminjam_id, pm.nama AS peminjam_nama,
                   p.aset_kode, p.mulai, p.selesai, p.status
            FROM peminjaman p
            JOIN peminjam pm ON pm.id = p.peminjam_id
            ORDER BY p.mulai, p.id
            """;

    private static final String SQL_PERBARUI_STATUS = "UPDATE peminjaman SET status = ? WHERE id = ?";

    private static final String SQL_CARI_PEMINJAM = "SELECT id, nama FROM peminjam WHERE id = ?";

    private static final String SQL_SEMUA_PEMINJAM = "SELECT id, nama FROM peminjam ORDER BY id";

    private static final String SQL_SIMPAN_PEMINJAM = """
            INSERT INTO peminjam (id, nama) VALUES (?, ?)
            ON CONFLICT (id) DO UPDATE SET nama = EXCLUDED.nama
            """;

    private final Supplier<Connection> sumberKoneksi;
    private final AsetDAO asetDao;

    public JdbcPeminjamanDAO(Supplier<Connection> sumberKoneksi, AsetDAO asetDao) {
        this.sumberKoneksi = sumberKoneksi;
        this.asetDao = asetDao;
    }

    @Override
    public void simpan(Peminjaman peminjaman) {
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_SIMPAN)) {
            ps.setString(1, peminjaman.getId());
            ps.setString(2, peminjaman.getPeminjam().id());
            ps.setString(3, peminjaman.getAset().getKode());
            ps.setTimestamp(4, Timestamp.valueOf(peminjaman.getMulai()));
            ps.setTimestamp(5, Timestamp.valueOf(peminjaman.getSelesai()));
            ps.setString(6, peminjaman.getStatus().name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan peminjaman: " + peminjaman.getId(), e);
        }
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        BarisPeminjaman baris = null;
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_CARI_BY_ID)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                baris = bacaBaris(rs);
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari peminjaman: " + id, e);
        }

        // Koneksi peminjaman sudah ditutup sebelum memuat aset agar tidak menahan dua koneksi sekaligus.
        return Optional.of(bangunPeminjaman(baris));
    }

    public List<Peminjaman> semua() {
        List<BarisPeminjaman> barisDaftar = new ArrayList<>();
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_SEMUA);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                barisDaftar.add(bacaBaris(rs));
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memuat daftar peminjaman", e);
        }

        List<Peminjaman> hasil = new ArrayList<>(barisDaftar.size());
        for (BarisPeminjaman baris : barisDaftar) {
            hasil.add(bangunPeminjaman(baris));
        }
        return hasil;
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_PERBARUI_STATUS)) {
            ps.setString(1, status.name());
            ps.setString(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memperbarui status peminjaman: " + id, e);
        }
    }

    public Optional<Peminjam> cariPeminjam(String id) {
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_CARI_PEMINJAM)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Peminjam(rs.getString("id"), rs.getString("nama")));
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari peminjam: " + id, e);
        }
    }

    public List<Peminjam> semuaPeminjam() {
        List<Peminjam> hasil = new ArrayList<>();
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_SEMUA_PEMINJAM);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(new Peminjam(rs.getString("id"), rs.getString("nama")));
            }
            return hasil;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memuat daftar peminjam", e);
        }
    }

    public void simpanPeminjam(Peminjam peminjam) {
        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_SIMPAN_PEMINJAM)) {
            ps.setString(1, peminjam.id());
            ps.setString(2, peminjam.nama());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan peminjam: " + peminjam.id(), e);
        }
    }

    private static BarisPeminjaman bacaBaris(ResultSet rs) throws SQLException {
        return new BarisPeminjaman(
                rs.getString("id"),
                rs.getString("peminjam_id"),
                rs.getString("peminjam_nama"),
                rs.getString("aset_kode"),
                rs.getTimestamp("mulai").toLocalDateTime(),
                rs.getTimestamp("selesai").toLocalDateTime(),
                StatusPeminjaman.valueOf(rs.getString("status")));
    }

    private Peminjaman bangunPeminjaman(BarisPeminjaman baris) {
        Aset aset = asetDao.cariByKode(baris.asetKode())
                .orElseThrow(() -> new DataAksesException(
                        "Aset tidak ditemukan untuk peminjaman " + baris.id() + ": " + baris.asetKode(), null));
        Peminjaman peminjaman = new Peminjaman(
                baris.id(),
                new Peminjam(baris.peminjamId(), baris.peminjamNama()),
                aset,
                baris.mulai(),
                baris.selesai());
        peminjaman.setStatusDariPenyimpanan(baris.status());
        return peminjaman;
    }

    private record BarisPeminjaman(
            String id,
            String peminjamId,
            String peminjamNama,
            String asetKode,
            LocalDateTime mulai,
            LocalDateTime selesai,
            StatusPeminjaman status) {
    }
}
