package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.ReporteReservasResponse;
import upb.edu.atari.service.ReporteReservaService;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/reportes/reservas")
@SecurityRequirement(name = "sesionAtari")
public class ReporteReservaController {
    private final ReporteReservaService service;

    public ReporteReservaController(ReporteReservaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Cuenta reservas por sala y estado en un período inclusivo en hora de Bolivia")
    public ReporteReservasResponse consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) UUID salaId
    ) {
        return service.consultar(desde, hasta, salaId);
    }
}
