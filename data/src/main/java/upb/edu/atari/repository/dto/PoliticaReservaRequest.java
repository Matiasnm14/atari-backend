package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import upb.edu.atari.repository.enums.PeriodoCupo;

import java.time.Instant;
import java.util.UUID;

public record PoliticaReservaRequest(
        @NotNull Instant vigenteDesde,
        @Positive Integer duracionMaxMin,
        @PositiveOrZero Integer anticipacionMinimaMin,
        @PositiveOrZero Integer anticipacionMaximaMin,
        @Positive Integer maxReservasSimultaneas,
        @Positive Integer maxReservasPorPeriodo,
        PeriodoCupo periodo,
        @PositiveOrZero Integer plazoCancelacionMin,
        @PositiveOrZero Integer plazoModificacionMin,
        @NotNull UUID publicadoPor
) {
}
