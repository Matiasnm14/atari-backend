package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.UUID;

public record ReservaResponse(
        UUID id,
        UUID codigoConstancia,
        UUID estudianteId,
        UUID salaId,
        UUID politicaReservaId,
        Instant inicio,
        Instant fin,
        EstadoReserva estado,
        Instant confirmadaEn,
        Instant canceladaEn
) {
    public ReservaResponse(Reserva entity) {
        this(
                entity.getId(),
                entity.getCodigoConstancia(),
                entity.getEstudianteId(),
                entity.getSalaId(),
                entity.getPoliticaReservaId(),
                entity.getInicio(),
                entity.getFin(),
                entity.getEstado(),
                entity.getConfirmadaEn(),
                entity.getCanceladaEn()
        );
    }
}
