package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotNull;

import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.UUID;

public record ReservaRequest(
        @NotNull UUID estudianteId,
        @NotNull UUID salaId,
        @NotNull UUID politicaReservaId,
        @NotNull Instant inicio,
        @NotNull Instant fin,
        EstadoReserva estado,
        Instant canceladaEn
) {
}
