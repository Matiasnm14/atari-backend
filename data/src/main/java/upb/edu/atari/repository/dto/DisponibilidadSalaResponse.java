package upb.edu.atari.repository.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DisponibilidadSalaResponse(UUID salaId, LocalDate fecha, List<Franja> franjas, Integer duracionMaximaMin) {
    public DisponibilidadSalaResponse(UUID salaId, LocalDate fecha, List<Franja> franjas) {
        this(salaId, fecha, franjas, null);
    }

    public record Franja(Instant inicio, Instant fin, Estado estado) {
    }

    public enum Estado {
        LIBRE, OCUPADA, NO_HABILITADA
    }
}
