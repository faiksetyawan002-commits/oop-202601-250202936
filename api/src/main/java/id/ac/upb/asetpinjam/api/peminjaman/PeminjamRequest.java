package id.ac.upb.asetpinjam.api.peminjaman;

import jakarta.validation.constraints.NotBlank;

/** Badan permintaan untuk mendaftarkan/memperbarui peminjam. */
public record PeminjamRequest(
        @NotBlank(message = "id peminjam wajib diisi") String id,
        @NotBlank(message = "nama peminjam wajib diisi") String nama) {
}
