package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.UUID;

public record ConstanciaReservaResponse(
        UUID id,
        UUID codigoConstancia,
        UUID salaId,
        String salaNombre,
        Instant inicio,
        Instant fin,
        EstadoReserva estado,
        Integer plazoCancelacionMin,
        Integer plazoModificacionMin
) {
}
