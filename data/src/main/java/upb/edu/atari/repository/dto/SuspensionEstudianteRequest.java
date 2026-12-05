package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record SuspensionEstudianteRequest(
        @NotNull UUID estudianteId,
        @NotNull UUID aplicadaPor,
        @NotBlank @Size(max = 250) String motivo,
        @NotNull Instant inicio,
        @NotNull Instant fin,
        Instant levantadaEn,
        UUID levantadaPor,
        @Size(max = 250) String motivoLevantamiento
) {
}
