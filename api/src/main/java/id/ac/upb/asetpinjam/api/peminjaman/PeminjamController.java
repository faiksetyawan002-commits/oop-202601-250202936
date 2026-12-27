package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Peminjam;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint pengelola data peminjam. */
@RestController
@RequestMapping("/api/peminjam")
public class PeminjamController {

    private final PeminjamanService service;

    public PeminjamController(PeminjamanService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Peminjam> simpan(@Valid @RequestBody PeminjamRequest permintaan) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.daftarkanPeminjam(permintaan));
    }

    @GetMapping
    public List<Peminjam> semua() {
        return service.semuaPeminjam();
    }
}
