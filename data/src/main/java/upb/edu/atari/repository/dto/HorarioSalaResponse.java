package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.HorarioSala;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record HorarioSalaResponse(
        UUID id,
        UUID salaId,
        Short diaSemana,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        LocalTime abre,
        LocalTime cierra
) {
    public HorarioSalaResponse(HorarioSala entity) {
        this(entity.getId(), entity.getSalaId(), entity.getDiaSemana(), entity.getFechaInicio(), entity.getFechaFin(),
                entity.getAbre(), entity.getCierra());
    }
}
