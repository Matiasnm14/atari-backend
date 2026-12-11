package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.IncidenciaSala.Estado;
import upb.edu.atari.repository.entity.IncidenciaSala.Tipo;

import java.time.Instant;
import java.util.UUID;

public record IncidenciaSalaResponse(UUID id, String salaNombre, UUID reservaId, String codigoTitular,
                                   Tipo tipo, String detalle, Instant registradaEn, Estado estado,
                                   Instant revisadaEn, String codigoRevisor, String motivoRevision,
                                   UUID suspensionId, String motivoSuspension, Instant suspensionInicio,
                                   Instant suspensionFin, String codigoGestorSuspension, Instant levantadaEn,
                                   String motivoLevantamiento, String codigoGestorLevantamiento) {
}
