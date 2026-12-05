package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.CierreSala;

import java.time.Instant;
import java.util.UUID;

public record CierreSalaResponse(
        UUID id,
        UUID salaId,
        Instant inicio,
        Instant fin,
        String motivo,
        UUID registradoPor,
        Instant registradoEn
) {
    public CierreSalaResponse(CierreSala entity) {
        this(
                entity.getId(),
                entity.getSalaId(),
                entity.getInicio(),
                entity.getFin(),
                entity.getMotivo(),
                entity.getRegistradoPor(),
                entity.getRegistradoEn()
        );
    }
}
