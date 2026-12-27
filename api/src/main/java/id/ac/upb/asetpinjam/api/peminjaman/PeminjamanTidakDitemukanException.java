package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.exception.AsetPinjamException;

/** Dipetakan ke HTTP 404 oleh GlobalExceptionHandler. */
public class PeminjamanTidakDitemukanException extends AsetPinjamException {

    public PeminjamanTidakDitemukanException(String id) {
        super("Peminjaman dengan id " + id + " tidak ditemukan");
    }
}
