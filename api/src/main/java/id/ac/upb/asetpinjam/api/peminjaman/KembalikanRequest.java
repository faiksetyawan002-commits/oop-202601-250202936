package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Kondisi;
import java.time.LocalDateTime;

/** Opsi pengembalian aset (FR-5 & FR-6: kondisi kembali, waktu kembali, strategi denda). */
public record KembalikanRequest(Kondisi kondisiKembali, LocalDateTime waktuKembali, String tipeDenda) {
}
