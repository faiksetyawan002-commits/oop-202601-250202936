package id.ac.upb.asetpinjam.mahasiswa;

import static id.ac.upb.asetpinjam.TestSupport.pinjam;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.TestSupport;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tes buatan mahasiswa untuk melengkapi pembuktian aturan ambigu A-03, A-04, A-06, A-08, dan A-09
 * di docs/asumsi.md (Minggu 14).
 */
@Tag("week14")
class AturanAmbiguLengkapTest {

    @Test
    void terlambatSatuMenitDanDuaPuluhLimaJamDibulatkanKeAtas() {
        LocalDateTime selesai = LocalDateTime.of(2026, 12, 27, 11, 0);

        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai)).isEqualTo(0);
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.minusMinutes(10))).isEqualTo(0);
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.plusMinutes(1))).isEqualTo(1);
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.plusHours(24))).isEqualTo(1);
        assertThat(LayananDenda.hitungHariTerlambat(selesai, selesai.plusHours(25))).isEqualTo(2);
    }

    @Test
    void peminjamSamaBolehMeminjamAsetSamaDuaKaliDiHariSama() {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        Peminjam peminjam = TestSupport.peminjam("P-01");

        Peminjaman pagi = pinjam("PJ-PAGI", peminjam, TestSupport.ruang("R-1"), 8, 10);
        Peminjaman sore = pinjam("PJ-SORE", peminjam, TestSupport.ruang("R-1"), 13, 15);

        assertThatCode(() -> {
            jadwal.ajukan(pagi);
            jadwal.ajukan(sore);
        }).doesNotThrowAnyException();
        assertThat(jadwal.semuaUrutMulai()).hasSize(2);
    }

    @Test
    void asetRusakBeratSaatKembaliTidakBisaDipinjamLagi() {
        Aset laptop = TestSupport.laptop("L-1");
        laptop.setKondisi(Kondisi.RUSAK_BERAT);
        laptop.setStatus(StatusAset.RUSAK);

        assertThat(laptop.bisaDipinjam()).isFalse();
    }

    @Test
    void asetRusakSebelumSerahTerimaTidakLayakDipinjamDanBisaDibatalkan() {
        Aset ruang = TestSupport.ruang("R-1");
        Peminjaman p = pinjam("PJ-1", TestSupport.peminjam("P-01"), ruang, 9, 11);
        p.ubahStatus(StatusPeminjaman.DISETUJUI);

        ruang.setStatus(StatusAset.RUSAK);
        assertThat(ruang.bisaDipinjam()).isFalse();

        p.ubahStatus(StatusPeminjaman.DIBATALKAN);
        assertThat(p.getStatus()).isEqualTo(StatusPeminjaman.DIBATALKAN);
    }

    @Test
    void diajukanTidakBolehLangsungDibatalkanTetapiDisetujuiBoleh() {
        Peminjaman diajukan = pinjam("PJ-1", TestSupport.peminjam("P-01"), TestSupport.ruang("R-1"), 9, 11);
        assertThatThrownBy(() -> diajukan.ubahStatus(StatusPeminjaman.DIBATALKAN))
                .isInstanceOf(StatusTidakSahException.class);

        diajukan.ubahStatus(StatusPeminjaman.DISETUJUI);
        diajukan.ubahStatus(StatusPeminjaman.DIBATALKAN);
        assertThat(diajukan.getStatus()).isEqualTo(StatusPeminjaman.DIBATALKAN);
    }
}
