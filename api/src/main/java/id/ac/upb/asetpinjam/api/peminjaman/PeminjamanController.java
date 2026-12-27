package id.ac.upb.asetpinjam.api.peminjaman;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST untuk seluruh alur peminjaman (FR-2 s.d. FR-6).
 * Controller hanya menangani HTTP request/response dan mendelegasikan seluruh aturan ke PeminjamanService.
 */
@RestController
@RequestMapping("/api/peminjaman")
public class PeminjamanController {

    private final PeminjamanService service;

    public PeminjamanController(PeminjamanService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PeminjamanResponse> ajukan(@Valid @RequestBody AjukanPeminjamanRequest permintaan) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.ajukan(permintaan));
    }

    @GetMapping
    public List<PeminjamanResponse> semua() {
        return service.semua();
    }

    @GetMapping("/{id}")
    public PeminjamanResponse cari(@PathVariable String id) {
        return service.cari(id);
    }

    @PostMapping("/{id}/setujui")
    public PeminjamanResponse setujui(
            @PathVariable String id,
            @RequestBody(required = false) PersetujuanRequest permintaan) {
        return service.setujui(id, permintaan);
    }

    @PostMapping("/{id}/tolak")
    public PeminjamanResponse tolak(@PathVariable String id) {
        return service.tolak(id);
    }

    @PostMapping("/{id}/batal")
    public PembatalanResponse batalkan(
            @PathVariable String id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    LocalDateTime waktuBatal) {
        return service.batalkan(id, waktuBatal);
    }

    @PostMapping("/{id}/pinjam")
    public PeminjamanResponse pinjam(@PathVariable String id) {
        return service.pinjam(id);
    }

    @PostMapping("/{id}/kembalikan")
    public PengembalianResponse kembalikan(
            @PathVariable String id,
            @RequestBody(required = false) KembalikanRequest permintaan) {
        return service.kembalikan(id, permintaan);
    }
}
