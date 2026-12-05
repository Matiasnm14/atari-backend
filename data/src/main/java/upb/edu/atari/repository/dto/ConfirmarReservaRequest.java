package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record ConfirmarReservaRequest(
        @NotNull UUID salaId,
        @NotNull Instant inicio,
        @NotNull Instant fin
) {
}
