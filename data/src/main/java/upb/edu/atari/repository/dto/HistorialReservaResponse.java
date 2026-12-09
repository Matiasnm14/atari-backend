package upb.edu.atari.repository.dto;

import tools.jackson.databind.JsonNode;

import upb.edu.atari.repository.entity.HistorialReserva;
import upb.edu.atari.repository.enums.AccionReserva;

import java.time.Instant;
import java.util.UUID;

public record HistorialReservaResponse(
        UUID id,
        UUID reservaId,
        UUID actorId,
        AccionReserva accion,
        Instant fecha,
        String motivo,
        JsonNode antes,
        JsonNode despues,
        String codigoActor
) {
    public HistorialReservaResponse(HistorialReserva entity) {
        this(
                entity.getId(),
                entity.getReservaId(),
                entity.getActorId(),
                entity.getAccion(),
                entity.getFecha(),
                entity.getMotivo(),
                entity.getAntes(),
                entity.getDespues(),
                null
        );
    }
}
