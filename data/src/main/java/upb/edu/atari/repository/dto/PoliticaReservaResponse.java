package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.PoliticaReserva;
import upb.edu.atari.repository.enums.PeriodoCupo;

import java.time.Instant;
import java.util.UUID;

public record PoliticaReservaResponse(
        UUID id,
        Instant vigenteDesde,
        Integer duracionMaxMin,
        Integer anticipacionMinimaMin,
        Integer anticipacionMaximaMin,
        Integer maxReservasSimultaneas,
        Integer maxReservasPorPeriodo,
        PeriodoCupo periodo,
        Integer plazoCancelacionMin,
        Integer plazoModificacionMin,
        UUID publicadoPor,
        Instant publicadoEn
) {
    public PoliticaReservaResponse(PoliticaReserva entity) {
        this(
                entity.getId(),
                entity.getVigenteDesde(),
                entity.getDuracionMaxMin(),
                entity.getAnticipacionMinimaMin(),
                entity.getAnticipacionMaximaMin(),
                entity.getMaxReservasSimultaneas(),
                entity.getMaxReservasPorPeriodo(),
                entity.getPeriodo(),
                entity.getPlazoCancelacionMin(),
                entity.getPlazoModificacionMin(),
                entity.getPublicadoPor(),
                entity.getPublicadoEn()
        );
    }
}
