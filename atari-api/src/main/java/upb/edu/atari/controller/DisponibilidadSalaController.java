package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse;
import upb.edu.atari.service.CalendarioSalaService;
import upb.edu.atari.service.FranjasReservaService;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/salas")
@SecurityRequirement(name = "sesionAtari")
public class DisponibilidadSalaController {
    private final CalendarioSalaService calendario;
    private final FranjasReservaService franjas;

    public DisponibilidadSalaController(CalendarioSalaService calendario, FranjasReservaService franjas) {
        this.calendario = calendario;
        this.franjas = franjas;
    }

    @GetMapping("/{id}/disponibilidad")
    public DisponibilidadSalaResponse disponibilidad(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Parameter(description = "Devuelve las franjas seleccionables para reservar.")
            @RequestParam(defaultValue = "false") boolean porBloques
    ) {
        return porBloques ? franjas.consultar(id, fecha, null) : calendario.disponibilidad(id, fecha);
    }
}
