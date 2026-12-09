package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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

    @GetMapping("/{id}")
    public HistorialReservaResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }
}
