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

import upb.edu.atari.repository.dto.CierreSalaRequest;
import upb.edu.atari.repository.dto.CierreSalaResponse;
import upb.edu.atari.service.CierreSalaService;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/cierres-sala")
@SecurityRequirement(name = "crudBasic")
public class CierreSalaController {
    private final CierreSalaService service;

    public CierreSalaController(CierreSalaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CierreSalaResponse> crear(@Valid @RequestBody CierreSalaRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{id}")
    public CierreSalaResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public CierreSalaResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody CierreSalaRequest datos
    ) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
