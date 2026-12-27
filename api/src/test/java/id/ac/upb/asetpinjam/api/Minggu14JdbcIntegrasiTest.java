package id.ac.upb.asetpinjam.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import id.ac.upb.asetpinjam.dao.Koneksi;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tes integrasi end-to-end lapisan API dengan profil {@code jdbc} terhadap PostgreSQL.
 * Dilewati otomatis jika {@code DB_URL} belum diatur.
 */
@Tag("week14")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("jdbc")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class Minggu14JdbcIntegrasiTest {

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void bersihkanDatabase() throws SQLException {
        try (Connection c = Koneksi.baru(); Statement s = c.createStatement()) {
            s.executeUpdate("DELETE FROM peminjaman");
            s.executeUpdate("DELETE FROM aset");
            s.executeUpdate("INSERT INTO peminjam (id, nama) VALUES ('P-01', 'Peminjam Contoh') ON CONFLICT (id) DO NOTHING");
        }
    }

    @Test
    void alurPenuhAsetDanPeminjamanTersimpanDiPostgresql() throws Exception {
        mvc.perform(post("/api/aset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"RUANG\",\"kode\":\"R-DB1\",\"nama\":\"Lab JDBC\",\"kapasitas\":45}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kode").value("R-DB1"));

        // Duplikat aset di PostgreSQL -> 409 KesalahanApi
        mvc.perform(post("/api/aset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"RUANG\",\"kode\":\"R-DB1\",\"nama\":\"Duplikat\",\"kapasitas\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mvc.perform(post("/api/peminjaman")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id":"PJ-DB1",
                                  "peminjamId":"P-01",
                                  "asetKode":"R-DB1",
                                  "mulai":"2026-12-27T09:00:00",
                                  "selesai":"2026-12-27T11:00:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DIAJUKAN"));

        mvc.perform(post("/api/peminjaman/PJ-DB1/setujui"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISETUJUI"));

        mvc.perform(post("/api/peminjaman/PJ-DB1/pinjam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIPINJAM"));

        mvc.perform(post("/api/peminjaman/PJ-DB1/kembalikan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kondisiKembali\":\"BAIK\",\"waktuKembali\":\"2026-12-27T11:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.peminjaman.status").value("DIKEMBALIKAN"))
                .andExpect(jsonPath("$.denda").value(0));

        mvc.perform(get("/api/laporan/aset-per-jenis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RUANG").value(1));

        mvc.perform(get("/api/laporan/peminjaman-per-periode"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPeminjaman").value(1))
                .andExpect(jsonPath("$.perStatus.DIKEMBALIKAN").value(1));
    }
}
