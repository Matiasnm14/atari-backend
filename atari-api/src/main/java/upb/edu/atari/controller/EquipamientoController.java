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

import upb.edu.atari.repository.dto.EquipamientoRequest;
import upb.edu.atari.repository.dto.EquipamientoResponse;
import upb.edu.atari.service.EquipamientoService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/equipamientos")
@SecurityRequirement(name = "sesionAtari")
public class EquipamientoController {
    private final EquipamientoService service;

    public EquipamientoController(EquipamientoService service) {
        this.service = service;
    }

    @GetMapping
    public List<EquipamientoResponse> listar() {
        return service.listar();
    }

    @PostMapping
    public ResponseEntity<EquipamientoResponse> crear(@Valid @RequestBody EquipamientoRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{id}")
    public EquipamientoResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public EquipamientoResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody EquipamientoRequest datos
    ) {
        return service.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
