package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipamientoRequest(
        @NotBlank @Size(max = 100) String nombre
) {
}
