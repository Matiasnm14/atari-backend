package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.ConfirmarReservaRequest;
import upb.edu.atari.repository.dto.ReservaResponse;
import upb.edu.atari.service.ReservaService;

import java.util.UUID;

@RestController
public class ReservaEstudianteController {
    private final ReservaService reservas;

    public ReservaEstudianteController(ReservaService reservas) {
        this.reservas = reservas;
    }

    @PostMapping("/api/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "sesionAtari")
    public ReservaResponse confirmar(@AuthenticationPrincipal UUID estudianteId,
                                     @Valid @RequestBody ConfirmarReservaRequest datos) {
        return reservas.confirmar(estudianteId, datos);
    }
}
