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

import upb.edu.atari.repository.dto.UsuarioUniversitarioRequest;
import upb.edu.atari.repository.dto.UsuarioUniversitarioResponse;
import upb.edu.atari.service.UsuarioUniversitarioService;

import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/usuarios-universitarios")
@SecurityRequirement(name = "sesionAtari")
public class UsuarioUniversitarioController {
    private final UsuarioUniversitarioService service;

    public UsuarioUniversitarioController(UsuarioUniversitarioService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<UsuarioUniversitarioResponse> crear(@Valid @RequestBody UsuarioUniversitarioRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{id}")
    public UsuarioUniversitarioResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public UsuarioUniversitarioResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody UsuarioUniversitarioRequest datos
    ) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
