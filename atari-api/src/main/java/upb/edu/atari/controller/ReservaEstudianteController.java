package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.ConfirmarReservaRequest;
import upb.edu.atari.repository.dto.ConstanciaReservaResponse;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse;
import upb.edu.atari.repository.dto.ReservaResponse;
import upb.edu.atari.service.ReservaService;
import upb.edu.atari.service.FranjasReservaService;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.EstudianteNoHabilitadoException;
import upb.edu.atari.service.exception.EstudianteSuspendidoException;
import upb.edu.atari.service.exception.FechaNoPermitidaException;
import upb.edu.atari.service.exception.IntervaloCatalogoInvalidoException;
import upb.edu.atari.service.exception.LimiteReservaException;
import upb.edu.atari.service.exception.PoliticaNoVigenteException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@SecurityRequirement(name = "sesionAtari")
public class ReservaEstudianteController {
    private final ReservaService reservas;
    private final FranjasReservaService franjas;
    private final RegistroFallosReserva registroFallos;

    public ReservaEstudianteController(ReservaService reservas, FranjasReservaService franjas, RegistroFallosReserva registroFallos) {
        this.reservas = reservas;
        this.franjas = franjas;
        this.registroFallos = registroFallos;
    }

    @PostMapping("/api/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResponse confirmar(@AuthenticationPrincipal UUID estudianteId,
                                     @Valid @RequestBody ConfirmarReservaRequest datos) {
        try {
            return reservas.confirmar(estudianteId, datos);
        } catch (ConflictoCatalogoException | EstudianteNoHabilitadoException | EstudianteSuspendidoException | FechaNoPermitidaException
                 | IntervaloCatalogoInvalidoException | LimiteReservaException | PoliticaNoVigenteException
                 | RecursoNoEncontradoException error) {
            throw error;
        } catch (RuntimeException error) {
            throw registroFallos.clasificar(error);
        }
    }

    @GetMapping("/api/reservas")
    public List<ConstanciaReservaResponse> listarPropias(@AuthenticationPrincipal UUID estudianteId) {
        return reservas.listarPropias(estudianteId);
    }

    @GetMapping("/api/reservas/{id}/constancia")
    public ConstanciaReservaResponse obtenerConstancia(@AuthenticationPrincipal UUID estudianteId, @PathVariable UUID id) {
        return reservas.obtenerConstanciaPropia(estudianteId, id);
    }

    @PostMapping("/api/reservas/{id}/cancelacion")
    public ReservaResponse cancelar(@AuthenticationPrincipal UUID estudianteId, @PathVariable UUID id) {
        return reservas.cancelarPropia(estudianteId, id);
    }

    @PatchMapping("/api/reservas/{id}")
    public ReservaResponse modificar(@AuthenticationPrincipal UUID estudianteId, @PathVariable UUID id,
                                      @Valid @RequestBody ConfirmarReservaRequest datos) {
        return reservas.modificarPropia(estudianteId, id, datos);
    }

    @GetMapping("/api/reservas/{id}/disponibilidad")
    public DisponibilidadSalaResponse disponibilidadParaModificar(@AuthenticationPrincipal UUID estudianteId,
            @PathVariable UUID id, @RequestParam UUID salaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        reservas.obtenerConstanciaPropia(estudianteId, id);
        return franjas.consultar(salaId, fecha, id);
    }
}
