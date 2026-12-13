package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.enums.EstadoHabilitacion;

import java.time.Instant;
import java.util.UUID;

public record IdentidadResponse(
        UUID usuarioId,
        String codigoUniversitario,
        String nombreCompleto,
        boolean esGestor,
        EstadoHabilitacion habilitacion,
        boolean puedeReservar,
        Instant suspendidoHasta,
        Instant proximaSuspensionEn
) {
}
