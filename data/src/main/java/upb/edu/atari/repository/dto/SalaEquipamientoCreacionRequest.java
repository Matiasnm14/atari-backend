package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record SalaEquipamientoCreacionRequest(
        @NotNull UUID salaId,
        @NotNull UUID equipamientoId,
        @Positive Integer cantidad
) {
}
