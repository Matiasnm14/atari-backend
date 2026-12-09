package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record CierresSalaRequest(
        @NotEmpty Set<@NotNull UUID> salaIds,
        @NotNull Instant inicio,
        @NotNull Instant fin,
        @NotBlank @Size(max = 250) String motivo
) {
}
