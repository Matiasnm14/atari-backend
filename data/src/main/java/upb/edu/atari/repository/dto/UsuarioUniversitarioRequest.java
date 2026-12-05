package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioUniversitarioRequest(
        @NotBlank @Size(max = 40) String codigoUniversitario,
        @Size(max = 160) String nombreCompleto,
        Boolean esGestor,
        Boolean activo
) {
}
