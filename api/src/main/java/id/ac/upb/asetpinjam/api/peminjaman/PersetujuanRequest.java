package id.ac.upb.asetpinjam.api.peminjaman;

/** Opsi persetujuan peminjaman (FR-4: alat lab risiko tinggi memerlukan konfirmasi). */
public record PersetujuanRequest(Boolean konfirmasiRisikoTinggi, String catatan) {
}
