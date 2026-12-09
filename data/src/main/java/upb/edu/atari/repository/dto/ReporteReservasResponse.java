package upb.edu.atari.repository.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ReporteReservasResponse(
        LocalDate desde,
        LocalDate hasta,
        UUID salaId,
        long confirmadas,
        long canceladas,
        long total,
        List<ReservasPorSalaResponse> porSala
) {
}
