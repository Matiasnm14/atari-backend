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

import upb.edu.atari.repository.dto.PerfilEstudianteCreacionRequest;
import upb.edu.atari.repository.dto.PerfilEstudianteRequest;
import upb.edu.atari.repository.dto.PerfilEstudianteResponse;
import upb.edu.atari.service.PerfilEstudianteService;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/perfiles-estudiante")
@SecurityRequirement(name = "sesionAtari")
public class PerfilEstudianteController {
    private final PerfilEstudianteService service;

    public PerfilEstudianteController(PerfilEstudianteService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PerfilEstudianteResponse> crear(@Valid @RequestBody PerfilEstudianteCreacionRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{usuarioId}")
                .buildAndExpand(entity.usuarioId())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{usuarioId}")
    public PerfilEstudianteResponse obtener(@PathVariable UUID usuarioId) {
        return service.obtener(usuarioId);
    }

    @PutMapping("/{usuarioId}")
    public PerfilEstudianteResponse actualizar(
            @PathVariable UUID usuarioId,
            @Valid @RequestBody PerfilEstudianteRequest datos
    ) {
        return service.actualizar(usuarioId, datos);
    }

    @DeleteMapping("/{usuarioId}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID usuarioId) {
        service.eliminar(usuarioId);
        return ResponseEntity.noContent().build();
    }
}
