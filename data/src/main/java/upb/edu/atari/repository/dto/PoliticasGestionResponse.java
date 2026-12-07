package upb.edu.atari.repository.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PoliticasGestionResponse(Instant consultadaEn, UUID vigenteId, List<PoliticaReservaResponse> versiones) {
}
