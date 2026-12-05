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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import upb.edu.atari.repository.dto.SalaEquipamientoCreacionRequest;
import upb.edu.atari.repository.dto.SalaEquipamientoRequest;
import upb.edu.atari.repository.dto.SalaEquipamientoResponse;
import upb.edu.atari.service.SalaEquipamientoService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/salas-equipamientos")
@SecurityRequirement(name = "sesionAtari")
public class SalaEquipamientoController {
    private final SalaEquipamientoService service;

    public SalaEquipamientoController(SalaEquipamientoService service) {
        this.service = service;
    }

    @GetMapping
    public List<SalaEquipamientoResponse> listar(@RequestParam UUID salaId) {
        return service.listar(salaId);
    }

    @PostMapping
    public ResponseEntity<SalaEquipamientoResponse> crear(@Valid @RequestBody SalaEquipamientoCreacionRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{salaId}/{equipamientoId}")
                .buildAndExpand(entity.salaId(), entity.equipamientoId())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @GetMapping("/{salaId}/{equipamientoId}")
    public SalaEquipamientoResponse obtener(@PathVariable UUID salaId, @PathVariable UUID equipamientoId) {
        return service.obtener(salaId, equipamientoId);
    }

    @PutMapping("/{salaId}/{equipamientoId}")
    public SalaEquipamientoResponse actualizar(
            @PathVariable UUID salaId,
            @PathVariable UUID equipamientoId,
            @Valid @RequestBody SalaEquipamientoRequest datos
    ) {
        return service.actualizar(salaId, equipamientoId, datos);
    }

    @DeleteMapping("/{salaId}/{equipamientoId}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID salaId, @PathVariable UUID equipamientoId) {
        service.eliminar(salaId, equipamientoId);
        return ResponseEntity.noContent().build();
    }
}
