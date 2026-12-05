package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import upb.edu.atari.repository.dto.HistorialReservaRequest;
import upb.edu.atari.repository.dto.HistorialReservaResponse;
import upb.edu.atari.service.HistorialReservaService;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/historial-reserva")
@SecurityRequirement(name = "sesionAtari")
public class HistorialReservaController {
    private final HistorialReservaService service;

    public HistorialReservaController(HistorialReservaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<HistorialReservaResponse> crear(@Valid @RequestBody HistorialReservaRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{id}")
    public HistorialReservaResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public HistorialReservaResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody HistorialReservaRequest datos
    ) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
