package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.SuspensionEstudiante;

import java.time.Instant;
import java.util.UUID;

public record SuspensionEstudianteResponse(
        UUID id,
        UUID estudianteId,
        UUID aplicadaPor,
        Instant registradaEn,
        String motivo,
        Instant inicio,
        Instant fin,
        Instant levantadaEn,
        UUID levantadaPor,
        String motivoLevantamiento
) {
    public SuspensionEstudianteResponse(SuspensionEstudiante entity) {
        this(
                entity.getId(),
                entity.getEstudianteId(),
                entity.getAplicadaPor(),
                entity.getRegistradaEn(),
                entity.getMotivo(),
                entity.getInicio(),
                entity.getFin(),
                entity.getLevantadaEn(),
                entity.getLevantadaPor(),
                entity.getMotivoLevantamiento()
        );
    }
}
