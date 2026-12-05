package upb.edu.atari.repository.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import upb.edu.atari.repository.enums.AccionReserva;

import java.util.UUID;

public record HistorialReservaRequest(
        @NotNull UUID reservaId,
        @NotNull UUID actorId,
        @NotNull AccionReserva accion,
        @Size(max = 250) String motivo,
        JsonNode antes,
        @NotNull JsonNode despues
) {
}
