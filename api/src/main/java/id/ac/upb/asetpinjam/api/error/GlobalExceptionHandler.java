package id.ac.upb.asetpinjam.api.error;

import id.ac.upb.asetpinjam.api.aset.AsetSudahAdaException;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanSudahAdaException;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanTidakDitemukanException;
import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Minggu 12-14: satu tempat memetakan seluruh exception domain, validasi, dan database
 * ke respons HTTP seragam berbentuk {@link KesalahanApi}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<KesalahanApi> tanganiValidasi(MethodArgumentNotValidException e) {
        Map<String, String> kesalahan = new LinkedHashMap<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            kesalahan.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return respons(HttpStatus.BAD_REQUEST, "Validasi input gagal", kesalahan);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<KesalahanApi> tanganiJsonTidakValid(HttpMessageNotReadableException e) {
        return respons(HttpStatus.BAD_REQUEST, "Format JSON atau nilai enum/tanggal tidak valid", Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<KesalahanApi> tanganiArgumenTidakValid(IllegalArgumentException e) {
        return respons(HttpStatus.BAD_REQUEST, e.getMessage(), Map.of());
    }

    @ExceptionHandler({AsetTidakDitemukanException.class, PeminjamanTidakDitemukanException.class})
    public ResponseEntity<KesalahanApi> tanganiTidakDitemukan(RuntimeException e) {
        return respons(HttpStatus.NOT_FOUND, e.getMessage(), Map.of());
    }

    @ExceptionHandler({
            AsetSudahAdaException.class,
            PeminjamanSudahAdaException.class,
            PeminjamanBentrokException.class,
            KuotaHabisException.class,
            StatusTidakSahException.class
    })
    public ResponseEntity<KesalahanApi> tanganiKonflik(RuntimeException e) {
        return respons(HttpStatus.CONFLICT, e.getMessage(), Map.of());
    }

    @ExceptionHandler(DataAksesException.class)
    public ResponseEntity<KesalahanApi> tanganiDataAkses(DataAksesException e) {
        if (e.getCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
            return respons(HttpStatus.CONFLICT, "Data dengan kunci yang sama sudah ada di database", Map.of());
        }
        return respons(HttpStatus.INTERNAL_SERVER_ERROR, "Terjadi kesalahan akses database", Map.of());
    }

    private static ResponseEntity<KesalahanApi> respons(
            HttpStatus status, String pesan, Map<String, String> kesalahan) {
        return ResponseEntity.status(status).body(new KesalahanApi(status.value(), pesan, kesalahan));
    }
}
