package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.enums.EstadoHabilitacion;

import java.time.Instant;

public record PerfilEstudianteRequest(
        EstadoHabilitacion habilitacion,
        Instant verificadoEn
) {
}
