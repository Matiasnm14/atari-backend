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

import upb.edu.atari.repository.dto.SuspensionEstudianteRequest;
import upb.edu.atari.repository.dto.SuspensionEstudianteResponse;
import upb.edu.atari.service.SuspensionEstudianteService;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/suspensiones-estudiante")
@SecurityRequirement(name = "sesionAtari")
public class SuspensionEstudianteController {
    private final SuspensionEstudianteService service;

    public SuspensionEstudianteController(SuspensionEstudianteService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<SuspensionEstudianteResponse> crear(@Valid @RequestBody SuspensionEstudianteRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{id}")
    public SuspensionEstudianteResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public SuspensionEstudianteResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody SuspensionEstudianteRequest datos
    ) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
