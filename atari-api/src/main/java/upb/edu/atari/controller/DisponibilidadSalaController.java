package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse;
import upb.edu.atari.repository.dto.SalaResponse;
import upb.edu.atari.service.CalendarioSalaService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/salas")
@SecurityRequirement(name = "sesionAtari")
public class DisponibilidadSalaController {
    private final CalendarioSalaService calendario;

    public DisponibilidadSalaController(CalendarioSalaService calendario) {
        this.calendario = calendario;
    }

    @GetMapping
    public List<SalaResponse> listar() {
        return calendario.listarHabilitadas();
    }

    @GetMapping("/{id}/disponibilidad")
    public DisponibilidadSalaResponse disponibilidad(
            @PathVariable UUID id, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return calendario.disponibilidad(id, fecha);
    }
}
