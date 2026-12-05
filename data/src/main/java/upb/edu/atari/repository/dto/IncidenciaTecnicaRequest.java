package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record IncidenciaTecnicaRequest(
        @NotNull UUID codigoCorrelacion,
        UUID reservaId,
        @NotBlank @Size(max = 50) String operacion,
        @NotBlank @Size(max = 50) String codigoError,
        @Size(max = 500) String detalleSeguro
) {
}
