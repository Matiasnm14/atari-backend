package upb.edu.atari.service.exception;

import upb.edu.atari.repository.entity.Reserva;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ReservasAfectadasException extends RuntimeException {
    private final List<ReservaAfectada> reservas;

    public ReservasAfectadasException(List<Reserva> reservas) {
        super("El cambio afecta reservas confirmadas. Revísalas antes de aplicar el cambio.");
        this.reservas = reservas.stream()
                .map(reserva -> new ReservaAfectada(
                        reserva.getId(), reserva.getSalaId(), reserva.getInicio(), reserva.getFin()
                ))
                .toList();
    }

    public List<ReservaAfectada> getReservas() {
        return reservas;
    }

    public record ReservaAfectada(UUID id, UUID salaId, Instant inicio, Instant fin) {
    }
}
