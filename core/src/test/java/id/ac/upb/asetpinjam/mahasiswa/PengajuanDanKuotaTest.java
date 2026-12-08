package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tes buatan mahasiswa untuk keputusan kuota DIAJUKAN, status non-aktif pada ajukan,
 * serta konsistensi state saat exception terjadi (Minggu 9).
 */
@Tag("week9")
class PengajuanDanKuotaTest {

    @Test
    void pengajuanBerstatusDiajukanTidakDihitungDalamKuotaLaptop() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(kuota);
        Peminjam peminjam = TestSupport.peminjam("P-01");

        for (int i = 1; i <= kuota; i++) {
            jadwal.ajukan(pinjam("a" + i, peminjam, TestSupport.laptop("L-" + i), 8, 9));
        }

        assertThatCode(() -> jadwal.ajukan(pinjam("extra", peminjam, TestSupport.laptop("L-EXTRA"), 8, 9)))
                .doesNotThrowAnyException();
        assertThat(jadwal.semuaUrutMulai()).hasSize(kuota + 1);
    }

    @Test
    void peminjamanDipinjamJugaDihitungDalamKuotaLaptop() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(kuota);
        Peminjam peminjam = TestSupport.peminjam("P-02");

        for (int i = 1; i <= kuota; i++) {
            Peminjaman p = pinjam("d" + i, peminjam, TestSupport.laptop("L-" + i), 8, 9);
            p.ubahStatus(StatusPeminjaman.DISETUJUI);
            p.ubahStatus(StatusPeminjaman.DIPINJAM);
            jadwal.tambah(p);
        }

        Peminjaman lagi = pinjam("lebih", peminjam, TestSupport.laptop("L-BARU"), 8, 9);
        assertThatThrownBy(() -> jadwal.ajukan(lagi))
                .isInstanceOf(KuotaHabisException.class)
                .hasMessageContaining("P-02")
                .hasMessageContaining(String.valueOf(kuota));
        assertThat(jadwal.semuaUrutMulai()).hasSize(kuota);
    }

    @Test
    void peminjamanDitolakDibatalkanDikembalikanTidakMenghitungKuotaDanTidakMenempatiJadwal() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(kuota);
        Peminjam peminjam = TestSupport.peminjam("P-03");

        Peminjaman ditolak = pinjam("t1", peminjam, TestSupport.laptop("L-1"), 9, 11);
        ditolak.ubahStatus(StatusPeminjaman.DITOLAK);
        jadwal.tambah(ditolak);

        Peminjaman dibatalkan = pinjam("t2", peminjam, TestSupport.laptop("L-2"), 9, 11);
        dibatalkan.ubahStatus(StatusPeminjaman.DISETUJUI);
        dibatalkan.ubahStatus(StatusPeminjaman.DIBATALKAN);
        jadwal.tambah(dibatalkan);

        Peminjaman dikembalikan = pinjam("t3", peminjam, TestSupport.laptop("L-3"), 9, 11);
        dikembalikan.ubahStatus(StatusPeminjaman.DISETUJUI);
        dikembalikan.ubahStatus(StatusPeminjaman.DIPINJAM);
        dikembalikan.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);
        jadwal.tambah(dikembalikan);

        assertThatCode(() -> jadwal.ajukan(pinjam("u1", peminjam, TestSupport.laptop("L-1"), 9, 11)))
                .doesNotThrowAnyException();
        assertThatCode(() -> jadwal.ajukan(pinjam("u2", peminjam, TestSupport.laptop("L-2"), 9, 11)))
                .doesNotThrowAnyException();
    }

    @Test
    void ajukanGagalKarenaKuotaTidakMenambahkanKeJadwal() {
        int kuota = Varian.aktif().kuotaLaptop;
        JadwalPeminjaman jadwal = new JadwalPeminjaman(kuota);
        Peminjam peminjam = TestSupport.peminjam("P-04");

        for (int i = 1; i <= kuota; i++) {
            Peminjaman p = pinjam("k" + i, peminjam, TestSupport.laptop("L-" + i), 10, 12);
            p.ubahStatus(StatusPeminjaman.DISETUJUI);
            jadwal.tambah(p);
        }

        assertThatThrownBy(() -> jadwal.ajukan(pinjam("gagal", peminjam, TestSupport.laptop("L-99"), 10, 12)))
                .isInstanceOf(KuotaHabisException.class);
        assertThat(jadwal.semuaUrutMulai()).extracting(Peminjaman::getId).doesNotContain("gagal");
    }

    @Test
    void ubahStatusKeNullMelemparStatusTidakSahDanTidakMengubahStatus() {
        Peminjaman p = pinjam("p-null", TestSupport.peminjam("P-05"), TestSupport.ruang("R-1"), 8, 9);
        assertThatThrownBy(() -> p.ubahStatus(null))
                .isInstanceOf(StatusTidakSahException.class)
                .hasMessageContaining("DIAJUKAN");
        assertThat(p.getStatus()).isEqualTo(StatusPeminjaman.DIAJUKAN);
    }
}
