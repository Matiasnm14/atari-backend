package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.UUID;

public record ReservaGestionResponse(
        UUID id,
        UUID codigoConstancia,
        UUID estudianteId,
        String codigoEstudiante,
        UUID salaId,
        String salaNombre,
        UUID politicaReservaId,
        Instant inicio,
        Instant fin,
        EstadoReserva estado,
        Instant confirmadaEn,
        Instant canceladaEn
) {
}
