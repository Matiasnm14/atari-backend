package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.Positive;

public record SalaEquipamientoRequest(
        @Positive Integer cantidad
) {
}
