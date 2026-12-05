package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.IncidenciaTecnica;

import java.time.Instant;
import java.util.UUID;

public record IncidenciaTecnicaResponse(
        UUID id,
        UUID codigoCorrelacion,
        UUID reservaId,
        String operacion,
        String codigoError,
        String detalleSeguro,
        Instant ocurridaEn
) {
    public IncidenciaTecnicaResponse(IncidenciaTecnica entity) {
        this(
                entity.getId(),
                entity.getCodigoCorrelacion(),
                entity.getReservaId(),
                entity.getOperacion(),
                entity.getCodigoError(),
                entity.getDetalleSeguro(),
                entity.getOcurridaEn()
        );
    }
}
