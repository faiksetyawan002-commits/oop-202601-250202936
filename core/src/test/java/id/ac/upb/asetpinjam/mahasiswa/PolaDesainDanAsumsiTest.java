package id.ac.upb.asetpinjam.mahasiswa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.denda.DendaFlat;
import id.ac.upb.asetpinjam.denda.DendaProgresif;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.TingkatRisiko;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Tes buatan mahasiswa untuk pola Factory, Strategy, dan asumsi bisnis (A-02 dan A-05) pada Minggu 10.
 */
@Tag("week10")
class PolaDesainDanAsumsiTest {

    @Test
    void normalisasiAsetMenjagaFormatAsliDanMenolakSpasiSaja() {
        Aset ruang = AsetFactory.buat(JenisAset.RUANG, " r-01 ", "  Ruang Seminar ", "40");
        assertThat(ruang.getKode()).isEqualTo(" r-01 ");
        assertThat(ruang.getNama()).isEqualTo("  Ruang Seminar ");

        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "   ", "Aula", "40"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ruang.setNama("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dendaProgresifNaikSetelahHariKetujuhSesuaiAsumsi() {
        Aset laptop = AsetFactory.buat(JenisAset.LAPTOP, "L-10", "Laptop Praktikum", "i5/16GB", "INV-10");
        LayananDenda layananProgresif = new LayananDenda(new DendaProgresif());
        LayananDenda layananFlat = new LayananDenda(new DendaFlat());

        assertThat(layananProgresif.hitung(laptop, 7)).isEqualTo(layananFlat.hitung(laptop, 7));

        long tarifHarian = laptop.hitungDenda(1);
        long harapanHari10 = layananFlat.hitung(laptop, 10) + (3 * tarifHarian);
        assertThat(layananProgresif.hitung(laptop, 10)).isEqualTo(harapanHari10);
    }

    @Test
    void asetRusakBeratAtauSedangDipinjamTidakBisaDipinjam() {
        Aset alat = AsetFactory.buat(JenisAset.ALAT_LAB, "T-10", "Mikroskop", "Lab Biologi", "tinggi");
        assertThat(alat).isInstanceOf(AlatLab.class);
        assertThat(((AlatLab) alat).getTingkatRisiko()).isEqualTo(TingkatRisiko.TINGGI);
        assertThat(alat.bisaDipinjam()).isTrue();

        alat.setKondisi(Kondisi.RUSAK_BERAT);
        assertThat(alat.bisaDipinjam()).isFalse();

        alat.setKondisi(Kondisi.BAIK);
        alat.setStatus(StatusAset.DIPINJAM);
        assertThat(alat.bisaDipinjam()).isFalse();
    }

    @Test
    void layananDendaMenghitungSesuaiTarifVarianDanStrategi() {
        Aset ruang = new Ruang("R-10", "Ruang Rapat", 15);
        long tarifDasar = Varian.aktif().dendaPerHari;

        LayananDenda flat = new LayananDenda(new DendaFlat());
        assertThat(flat.hitung(ruang, 3)).isEqualTo(3L * tarifDasar);
        assertThatThrownBy(() -> flat.hitung(null, 3)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void factoryMenolakAtributBerlebihKapasitasNolDanNull() {
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", "10", "ekstra"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.RUANG, "R-1", "Aula", "0"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.ALAT_LAB, "T-1", "Alat", "Lab", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AsetFactory.buat(JenisAset.LAPTOP, "L-1", "Laptop", (String[]) null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
