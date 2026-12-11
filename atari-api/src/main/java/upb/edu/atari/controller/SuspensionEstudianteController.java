package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.SuspensionEstudianteResponse;
import upb.edu.atari.service.SuspensionEstudianteService;

import java.util.UUID;

@RestController
@Profile({"demo", "test"})
@RequestMapping("/api/gestion/suspensiones-estudiante")
@SecurityRequirement(name = "sesionAtari")
public class SuspensionEstudianteController {
    private final SuspensionEstudianteService service;

    public SuspensionEstudianteController(SuspensionEstudianteService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public SuspensionEstudianteResponse obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }

    @PostMapping("/{id}/levantamiento")
    public SuspensionEstudianteResponse levantar(@AuthenticationPrincipal UUID gestorId, @PathVariable UUID id,
                                                  @Valid @RequestBody Levantamiento datos) {
        return service.levantar(id, gestorId, datos.motivo());
    }

    public record Levantamiento(@NotBlank @Size(max = 250) String motivo) {}
}
