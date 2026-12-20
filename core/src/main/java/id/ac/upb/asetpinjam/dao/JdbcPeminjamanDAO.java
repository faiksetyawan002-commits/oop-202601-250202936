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
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11. Aturan sama dengan JdbcAsetDAO. Aset dimuat lewat AsetDAO yang diberikan,
 * peminjam dari tabel peminjam (join atau query terpisah, keputusan Anda).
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

    private static final String SQL_PERBARUI_STATUS = "UPDATE peminjaman SET status = ? WHERE id = ?";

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
        String idDb;
        String peminjamId;
        String peminjamNama;
        String asetKode;
        LocalDateTime mulai;
        LocalDateTime selesai;
        StatusPeminjaman status;

        try (Connection c = sumberKoneksi.get();
                PreparedStatement ps = c.prepareStatement(SQL_CARI_BY_ID)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                idDb = rs.getString("id");
                peminjamId = rs.getString("peminjam_id");
                peminjamNama = rs.getString("peminjam_nama");
                asetKode = rs.getString("aset_kode");
                mulai = rs.getTimestamp("mulai").toLocalDateTime();
                selesai = rs.getTimestamp("selesai").toLocalDateTime();
                status = StatusPeminjaman.valueOf(rs.getString("status"));
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari peminjaman: " + id, e);
        }

        // Koneksi peminjaman sudah ditutup sebelum memuat aset agar tidak menahan dua koneksi sekaligus.
        Aset aset = asetDao.cariByKode(asetKode)
                .orElseThrow(() -> new DataAksesException(
                        "Aset tidak ditemukan untuk peminjaman " + idDb + ": " + asetKode, null));

        Peminjaman peminjaman = new Peminjaman(idDb, new Peminjam(peminjamId, peminjamNama), aset, mulai, selesai);
        peminjaman.setStatusDariPenyimpanan(status);
        return Optional.of(peminjaman);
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
}
