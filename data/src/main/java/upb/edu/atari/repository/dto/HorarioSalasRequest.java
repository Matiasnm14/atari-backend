package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

public record HorarioSalasRequest(
        @NotEmpty Set<@NotNull UUID> salaIds,
        @Min(1) @Max(7) Short diaSemana,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        @NotNull LocalTime abre,
        @NotNull LocalTime cierra
) {
}
