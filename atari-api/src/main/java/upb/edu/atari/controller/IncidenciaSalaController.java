package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.context.annotation.Profile;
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
import upb.edu.atari.repository.dto.IncidenciaSalaResponse;
import upb.edu.atari.repository.dto.SuspensionEstudianteResponse;
import upb.edu.atari.repository.entity.IncidenciaSala.Estado;
import upb.edu.atari.repository.entity.IncidenciaSala.Tipo;
import upb.edu.atari.service.IncidenciaSalaService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@Profile({"demo", "test"})
@SecurityRequirement(name = "sesionAtari")
public class IncidenciaSalaController {
    private final IncidenciaSalaService incidencias;

    public IncidenciaSalaController(IncidenciaSalaService incidencias) {
        this.incidencias = incidencias;
    }

    @PostMapping("/api/salas/{id}/incidencias")
    @ResponseStatus(HttpStatus.CREATED)
    public Registro reportar(@AuthenticationPrincipal UUID estudianteId, @PathVariable UUID id,
                              @Valid @RequestBody Reporte datos) {
        return new Registro(incidencias.reportar(estudianteId, id, datos.tipo(), datos.detalle()));
    }

    @GetMapping("/api/gestion/incidencias-sala")
    public List<IncidenciaSalaResponse> listar(@RequestParam(required = false) Estado estado) {
        return incidencias.listar(estado);
    }

    @PatchMapping("/api/gestion/incidencias-sala/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revisar(@AuthenticationPrincipal UUID gestorId, @PathVariable UUID id, @Valid @RequestBody Revision datos) {
        incidencias.revisar(id, gestorId, datos.confirmar(), datos.motivo());
    }

    @PostMapping("/api/gestion/incidencias-sala/{id}/suspension")
    @ResponseStatus(HttpStatus.CREATED)
    public SuspensionEstudianteResponse suspender(@AuthenticationPrincipal UUID gestorId, @PathVariable UUID id,
                                                    @Valid @RequestBody Suspension datos) {
        return incidencias.suspender(id, gestorId, datos.motivo(), datos.inicio(), datos.fin());
    }

    public record Registro(UUID id) {}
    public record Reporte(@NotNull Tipo tipo, @Size(max = 500) String detalle) {}
    public record Revision(@NotNull Boolean confirmar, @NotBlank @Size(max = 500) String motivo) {}
    public record Suspension(@NotBlank @Size(max = 250) String motivo, Instant inicio, @NotNull Instant fin) {}
}
