package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.HorarioSala;

import java.time.LocalTime;
import java.util.UUID;

public record HorarioSalaResponse(
        UUID id,
        UUID salaId,
        short diaSemana,
        LocalTime abre,
        LocalTime cierra
) {
    public HorarioSalaResponse(HorarioSala entity) {
        this(entity.getId(), entity.getSalaId(), entity.getDiaSemana(), entity.getAbre(), entity.getCierra());
    }
}
