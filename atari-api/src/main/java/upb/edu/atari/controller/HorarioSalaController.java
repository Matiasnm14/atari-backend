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

import upb.edu.atari.repository.dto.HorarioSalaRequest;
import upb.edu.atari.repository.dto.HorarioSalaResponse;
import upb.edu.atari.repository.dto.HorarioSalasRequest;
import upb.edu.atari.repository.dto.HorarioSalasResponse;
import upb.edu.atari.service.HorarioSalaService;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/horarios-sala")
@SecurityRequirement(name = "sesionAtari")
public class HorarioSalaController {
    private final HorarioSalaService service;

    public HorarioSalaController(HorarioSalaService service) {
        this.service = service;
    }

    @GetMapping
    public List<HorarioSalaResponse> listar(@RequestParam UUID salaId) {
        return service.listar(salaId);
    }

    @PostMapping
    public ResponseEntity<HorarioSalaResponse> crear(@Valid @RequestBody HorarioSalaRequest datos) {
        var entity = service.crear(datos);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(entity.id())
                .toUri();
        return ResponseEntity.created(location).body(entity);
    }

    @PostMapping("/lote")
    public HorarioSalasResponse crearParaSalas(@Valid @RequestBody HorarioSalasRequest datos) {
        return service.crearParaSalas(datos);
    }

    @GetMapping("/{id}")
    public HorarioSalaResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    public HorarioSalaResponse actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody HorarioSalaRequest datos,
            @RequestParam(required = false) Set<UUID> reservasAceptadas
    ) {
        return service.actualizar(id, datos, reservasAceptadas);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable UUID id,
                                         @RequestParam(required = false) Set<UUID> reservasAceptadas) {
        service.eliminar(id, reservasAceptadas);
        return ResponseEntity.noContent().build();
    }
}
