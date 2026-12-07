package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import upb.edu.atari.repository.dto.PoliticaReservaRequest;
import upb.edu.atari.repository.dto.PoliticaReservaResponse;
import upb.edu.atari.repository.dto.PoliticasGestionResponse;
import upb.edu.atari.service.PoliticaReservaService;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/politicas")
@SecurityRequirement(name = "sesionAtari")
public class PoliticaReservaController {
    private final PoliticaReservaService service;

    public PoliticaReservaController(PoliticaReservaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PoliticaReservaResponse> crear(@AuthenticationPrincipal UUID gestorId,
                                                          @Valid @RequestBody PoliticaReservaRequest datos) {
        var entity = service.crear(gestorId, datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping
    public PoliticasGestionResponse listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public PoliticaReservaResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public PoliticaReservaResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody PoliticaReservaRequest datos
    ) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
