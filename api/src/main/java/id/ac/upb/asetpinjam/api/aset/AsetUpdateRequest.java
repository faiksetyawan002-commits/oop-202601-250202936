package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.StatusAset;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Badan permintaan untuk memperbarui data aset (FR-1). */
public record AsetUpdateRequest(
        @NotBlank(message = "nama aset wajib diisi") String nama,
        @NotNull(message = "status aset wajib diisi") StatusAset status,
        @NotNull(message = "kondisi aset wajib diisi") Kondisi kondisi) {
}
