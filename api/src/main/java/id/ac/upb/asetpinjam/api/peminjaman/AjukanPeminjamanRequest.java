package id.ac.upb.asetpinjam.api.peminjaman;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Badan permintaan untuk mengajukan peminjaman baru (FR-2). */
public record AjukanPeminjamanRequest(
        @NotBlank(message = "id peminjaman wajib diisi") String id,
        @NotBlank(message = "id peminjam wajib diisi") String peminjamId,
        @NotBlank(message = "kode aset wajib diisi") String asetKode,
        @NotNull(message = "waktu mulai wajib diisi") LocalDateTime mulai,
        @NotNull(message = "waktu selesai wajib diisi") LocalDateTime selesai) {
}
