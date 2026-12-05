package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.PerfilEstudiante;
import upb.edu.atari.repository.enums.EstadoHabilitacion;

import java.time.Instant;
import java.util.UUID;

public record PerfilEstudianteResponse(
        UUID usuarioId,
        EstadoHabilitacion habilitacion,
        Instant verificadoEn
) {
    public PerfilEstudianteResponse(PerfilEstudiante entity) {
        this(entity.getUsuarioId(), entity.getHabilitacion(), entity.getVerificadoEn());
    }
}
