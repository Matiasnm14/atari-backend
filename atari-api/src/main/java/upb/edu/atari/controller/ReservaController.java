package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.CancelarReservaGestionRequest;
import upb.edu.atari.repository.dto.HistorialReservaResponse;
import upb.edu.atari.repository.dto.ModificarReservaGestionRequest;
import upb.edu.atari.repository.dto.ReservaGestionResponse;
import upb.edu.atari.repository.dto.ReservaResponse;
import upb.edu.atari.repository.enums.EstadoReserva;
import upb.edu.atari.service.ReservaService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/gestion/reservas")
@SecurityRequirement(name = "sesionAtari")
public class ReservaController {
    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReservaGestionResponse> listar(@RequestParam(required = false) UUID salaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) EstadoReserva estado) {
        return service.listarGestion(salaId, fecha, estado);
    }

    @GetMapping("/{id}")
    public ReservaGestionResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/historial")
    public List<HistorialReservaResponse> historial(@PathVariable UUID id) {
        return service.listarHistorialGestion(id);
    }

    @PatchMapping("/{id}")
    public ReservaResponse modificar(@AuthenticationPrincipal UUID gestorId, @PathVariable UUID id,
                                     @Valid @RequestBody ModificarReservaGestionRequest datos) {
        return service.modificarGestion(gestorId, id, datos);
    }

    @PostMapping("/{id}/cancelacion")
    public ReservaResponse cancelar(@AuthenticationPrincipal UUID gestorId, @PathVariable UUID id,
                                    @Valid @RequestBody CancelarReservaGestionRequest datos) {
        return service.cancelarGestion(gestorId, id, datos.motivo());
    }
}
