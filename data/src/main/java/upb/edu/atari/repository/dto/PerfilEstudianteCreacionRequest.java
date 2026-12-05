package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotNull;

import upb.edu.atari.repository.enums.EstadoHabilitacion;

import java.time.Instant;
import java.util.UUID;

public record PerfilEstudianteCreacionRequest(
        @NotNull UUID usuarioId,
        EstadoHabilitacion habilitacion,
        Instant verificadoEn
) {
}
