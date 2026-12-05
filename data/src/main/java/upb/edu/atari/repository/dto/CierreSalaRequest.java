package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CierreSalaRequest(
        @NotNull UUID salaId,
        @NotNull Instant inicio,
        @NotNull Instant fin,
        @NotBlank @Size(max = 250) String motivo,
        @NotNull UUID registradoPor
) {
}
