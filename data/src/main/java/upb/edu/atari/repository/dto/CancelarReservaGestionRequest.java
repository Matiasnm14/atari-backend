package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelarReservaGestionRequest(@NotBlank @Size(max = 250) String motivo) {
}
