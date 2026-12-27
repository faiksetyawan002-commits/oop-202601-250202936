package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Penyimpanan peminjaman di memori untuk profil default (pengujian tanpa DB). */
@Repository
public class InMemoryPeminjamanRepository implements PeminjamanRepository {

    private final Map<String, Peminjaman> daftarPeminjaman = new ConcurrentHashMap<>();
    private final Map<String, Peminjam> daftarPeminjam = new ConcurrentHashMap<>();

    public InMemoryPeminjamanRepository() {
        // Selaras dengan sql/seed.sql agar contoh peminjam P-01 langsung tersedia.
        daftarPeminjam.put("P-01", new Peminjam("P-01", "Peminjam Contoh"));
    }

    @Override
    public void simpan(Peminjaman peminjaman) {
        daftarPeminjaman.put(peminjaman.getId(), peminjaman);
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        return Optional.ofNullable(daftarPeminjaman.get(id));
    }

    @Override
    public List<Peminjaman> semua() {
        return daftarPeminjaman.values().stream()
                .sorted(Comparator.comparing(Peminjaman::getMulai).thenComparing(Peminjaman::getId))
                .toList();
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        Peminjaman ada = daftarPeminjaman.get(id);
        if (ada == null) {
            return false;
        }
        ada.setStatusDariPenyimpanan(status);
        return true;
    }

    @Override
    public Optional<Peminjam> cariPeminjamById(String id) {
        return Optional.ofNullable(daftarPeminjam.get(id));
    }

    @Override
    public List<Peminjam> semuaPeminjam() {
        return daftarPeminjam.values().stream()
                .sorted(Comparator.comparing(Peminjam::id))
                .toList();
    }

    @Override
    public void simpanPeminjam(Peminjam peminjam) {
        daftarPeminjam.put(peminjam.id(), peminjam);
    }
}
