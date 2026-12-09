package upb.edu.atari.repository.dto;

import java.util.UUID;

public record ReservasPorSalaResponse(
        UUID salaId,
        String salaNombre,
        long confirmadas,
        long canceladas,
        long total
) {
}
