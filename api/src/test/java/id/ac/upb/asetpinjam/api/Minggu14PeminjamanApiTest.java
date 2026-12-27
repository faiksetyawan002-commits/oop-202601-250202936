package id.ac.upb.asetpinjam.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import id.ac.upb.asetpinjam.config.Varian;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@Tag("week14")
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class Minggu14PeminjamanApiTest {

    @Autowired
    private MockMvc mvc;

    private void buatRuang(String kode) throws Exception {
        mvc.perform(post("/api/aset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"RUANG\",\"kode\":\"%s\",\"nama\":\"Ruang %s\",\"kapasitas\":40}"
                                .formatted(kode, kode)))
                .andExpect(status().isCreated());
    }

    private void buatLaptop(String kode) throws Exception {
        mvc.perform(post("/api/aset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"jenis\":\"LAPTOP\",\"kode\":\"%s\",\"nama\":\"Laptop %s\",\"spesifikasi\":\"i7\",\"nomorInventaris\":\"INV-%s\"}"
                                        .formatted(kode, kode, kode)))
                .andExpect(status().isCreated());
    }

    @Test
    void fr1UbahDanCariAsetDenganFilter() throws Exception {
        buatRuang("R-14A");
        buatLaptop("L-14A");

        mvc.perform(put("/api/aset/R-14A")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nama\":\"Aula Baru\",\"status\":\"TERSEDIA\",\"kondisi\":\"RUSAK_RINGAN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nama").value("Aula Baru"))
                .andExpect(jsonPath("$.kondisi").value("RUSAK_RINGAN"));

        mvc.perform(get("/api/aset").param("cari", "Aula").param("jenis", "RUANG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kode").value("R-14A"));
    }

    @Test
    void alurLengkapAjukanSetujuiPinjamDanKembalikanTerlambatDenganStrategy() throws Exception {
        buatLaptop("L-14B");
        long tarifLaptop = 2L * Varian.aktif().dendaPerHari;

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id":"PJ-100",
                                  "peminjamId":"P-01",
                                  "asetKode":"L-14B",
                                  "mulai":"2026-12-27T09:00:00",
                                  "selesai":"2026-12-27T11:00:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DIAJUKAN"));

        mvc.perform(post("/api/peminjaman/PJ-100/setujui"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISETUJUI"));

        mvc.perform(post("/api/peminjaman/PJ-100/pinjam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIPINJAM"));

        mvc.perform(get("/api/aset/L-14B")).andExpect(jsonPath("$.status").value("DIPINJAM"));

        // Terlambat 25 jam -> dibulatkan ke 2 hari (A-03), Strategy PROGRESIF <=7 hari sama dengan flat
        mvc.perform(post("/api/peminjaman/PJ-100/kembalikan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "kondisiKembali":"BAIK",
                                  "waktuKembali":"2026-12-28T12:00:00",
                                  "tipeDenda":"PROGRESIF"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.peminjaman.status").value("DIKEMBALIKAN"))
                .andExpect(jsonPath("$.hariTerlambat").value(2))
                .andExpect(jsonPath("$.denda").value(2L * tarifLaptop))
                .andExpect(jsonPath("$.aturanDenda").value("PROGRESIF"))
                .andExpect(jsonPath("$.perluGantiRugi").value(false));

        mvc.perform(get("/api/aset/L-14B")).andExpect(jsonPath("$.status").value("TERSEDIA"));
    }

    @Test
    void kembalikanTerlambatMenghitungDendaFlatDanProgresif() throws Exception {
        buatRuang("R-14F");
        buatRuang("R-14P");
        long tarifRuang = Varian.aktif().dendaPerHari;

        for (String[] pasang : new String[][] {{"PJ-FLAT", "R-14F"}, {"PJ-PROG", "R-14P"}}) {
            mvc.perform(post("/api/peminjaman")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":"%s","peminjamId":"P-01","asetKode":"%s","mulai":"2026-12-01T09:00:00","selesai":"2026-12-01T11:00:00"}
                                    """.formatted(pasang[0], pasang[1])))
                    .andExpect(status().isCreated());
            mvc.perform(post("/api/peminjaman/" + pasang[0] + "/setujui")).andExpect(status().isOk());
            mvc.perform(post("/api/peminjaman/" + pasang[0] + "/pinjam")).andExpect(status().isOk());
        }

        // Terlambat 10 hari: FLAT = 10 * tarif, PROGRESIF = 10 * tarif + 3 * tarif = 13 * tarif
        mvc.perform(post("/api/peminjaman/PJ-FLAT/kembalikan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"waktuKembali\":\"2026-12-11T11:00:00\",\"tipeDenda\":\"FLAT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.denda").value(10L * tarifRuang));

        mvc.perform(post("/api/peminjaman/PJ-PROG/kembalikan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"waktuKembali\":\"2026-12-11T11:00:00\",\"tipeDenda\":\"PROGRESIF\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.denda").value(13L * tarifRuang));
    }

    @Test
    void tolakBentrokBatasDurasiRuangDanKuotaLaptop() throws Exception {
        buatRuang("R-14B");

        // Durasi ruang melebihi Varian.aktif().batasDurasiJam (6 jam)
        int lebihJam = Varian.aktif().batasDurasiJam + 1;
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id":"PJ-DURASI",
                                  "peminjamId":"P-01",
                                  "asetKode":"R-14B",
                                  "mulai":"2026-12-27T08:00:00",
                                  "selesai":"2026-12-27T%02d:00:00"
                                }
                                """.formatted(8 + lebihJam)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Bentrok pada aset yang sama -> 409 KesalahanApi
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-1","peminjamId":"P-01","asetKode":"R-14B","mulai":"2026-12-27T09:00:00","selesai":"2026-12-27T11:00:00"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-2","peminjamId":"P-01","asetKode":"R-14B","mulai":"2026-12-27T10:00:00","selesai":"2026-12-27T12:00:00"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Uji kuota laptop saat setujui/ajukan
        int kuota = Varian.aktif().kuotaLaptop;
        for (int i = 1; i <= kuota; i++) {
            buatLaptop("L-Q" + i);
            mvc.perform(post("/api/peminjaman")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":"PJ-LQ%d","peminjamId":"P-01","asetKode":"L-Q%d","mulai":"2026-12-27T09:00:00","selesai":"2026-12-27T11:00:00"}
                                    """.formatted(i, i)))
                    .andExpect(status().isCreated());
            mvc.perform(post("/api/peminjaman/PJ-LQ" + i + "/setujui")).andExpect(status().isOk());
        }

        buatLaptop("L-QEXTRA");
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-LQEXTRA","peminjamId":"P-01","asetKode":"L-QEXTRA","mulai":"2026-12-27T09:00:00","selesai":"2026-12-27T11:00:00"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void persetujuanAlatLabRisikoTinggiWajibKonfirmasi() throws Exception {
        mvc.perform(post("/api/aset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"jenis":"ALAT_LAB","kode":"T-14","nama":"Sentrifus","laboratorium":"Lab Kimia","tingkatRisiko":"TINGGI"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-LAB","peminjamId":"P-01","asetKode":"T-14","mulai":"2026-12-27T09:00:00","selesai":"2026-12-27T11:00:00"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/peminjaman/PJ-LAB/setujui"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/peminjaman/PJ-LAB/setujui")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"konfirmasiRisikoTinggi\":true,\"catatan\":\"Sudah briefing K3\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISETUJUI"));
    }

    @Test
    void pengembalianKondisiMemburukMenandaiGantiRugiDanStatusRusak() throws Exception {
        buatRuang("R-14R");
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-RUSAK","peminjamId":"P-01","asetKode":"R-14R","mulai":"2026-12-27T09:00:00","selesai":"2026-12-27T11:00:00"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman/PJ-RUSAK/setujui")).andExpect(status().isOk());
        mvc.perform(post("/api/peminjaman/PJ-RUSAK/pinjam")).andExpect(status().isOk());

        mvc.perform(post("/api/peminjaman/PJ-RUSAK/kembalikan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kondisiKembali\":\"RUSAK_BERAT\",\"waktuKembali\":\"2026-12-27T10:30:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perluGantiRugi").value(true))
                .andExpect(jsonPath("$.kondisiAkhir").value("RUSAK_BERAT"));

        mvc.perform(get("/api/aset/R-14R"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUSAK"))
                .andExpect(jsonPath("$.kondisi").value("RUSAK_BERAT"));
    }

    @Test
    void serahTerimaDitolakJikaAsetRusakSetelahDisetujui() throws Exception {
        buatRuang("R-14S");
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-S","peminjamId":"P-01","asetKode":"R-14S","mulai":"2026-12-27T09:00:00","selesai":"2026-12-27T11:00:00"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman/PJ-S/setujui")).andExpect(status().isOk());

        mvc.perform(put("/api/aset/R-14S")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nama\":\"Ruang R-14S\",\"status\":\"RUSAK\",\"kondisi\":\"RUSAK_BERAT\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/peminjaman/PJ-S/pinjam"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pembatalanMendadakDanLaranganBatalDariDiajukan() throws Exception {
        buatRuang("R-14C");
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-C","peminjamId":"P-01","asetKode":"R-14C","mulai":"2026-12-27T10:00:00","selesai":"2026-12-27T12:00:00"}
                                """))
                .andExpect(status().isCreated());

        // DIAJUKAN tidak boleh langsung DIBATALKAN -> 409
        mvc.perform(post("/api/peminjaman/PJ-C/batal"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/peminjaman/PJ-C/setujui")).andExpect(status().isOk());

        // Batal 30 menit sebelum mulai -> pembatalanMendadak = true
        mvc.perform(post("/api/peminjaman/PJ-C/batal").param("waktuBatal", "2026-12-27T09:30:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.peminjaman.status").value("DIBATALKAN"))
                .andExpect(jsonPath("$.pembatalanMendadak").value(true))
                .andExpect(jsonPath("$.dendaPembatalan").value(0));
    }

    @Test
    void laporanPeminjamanPerPeriodeMemakaiStream() throws Exception {
        buatRuang("R-14L");
        buatLaptop("L-14L");

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-L1","peminjamId":"P-01","asetKode":"R-14L","mulai":"2026-12-10T09:00:00","selesai":"2026-12-10T11:00:00"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PJ-L2","peminjamId":"P-01","asetKode":"L-14L","mulai":"2026-12-20T09:00:00","selesai":"2026-12-20T11:00:00"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/laporan/peminjaman-per-periode")
                        .param("dari", "2026-12-01T00:00:00")
                        .param("sampai", "2026-12-15T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPeminjaman").value(1))
                .andExpect(jsonPath("$.perJenisAset.RUANG").value(1))
                .andExpect(jsonPath("$.perStatus.DIAJUKAN").value(1));
    }
}
