package upb.edu.atari.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import upb.edu.atari.repository.dto.ReporteReservasResponse;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.service.exception.LimiteReservaException;

import java.time.LocalDate;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ReporteReservaService {
    private final ReservaRepository reservas;
    private final SalaService salas;

    public ReporteReservaService(ReservaRepository reservas, SalaService salas) {
        this.reservas = reservas;
        this.salas = salas;
    }

    public ReporteReservasResponse consultar(LocalDate desde, LocalDate hasta, UUID salaId) {
        if (hasta.isBefore(desde)) {
            throw new LimiteReservaException("PERIODO_INVALIDO", "La fecha final debe ser igual o posterior a la inicial.");
        }
        if (salaId != null) {
            salas.obtener(salaId);
        }
        var zona = CalendarioSalaService.ZONA_HORARIA;
        var resultados = reservas.contarPorSala(desde.atStartOfDay(zona).toInstant(),
                hasta.plusDays(1).atStartOfDay(zona).toInstant(), salaId);
        long confirmadas = 0;
        long canceladas = 0;
        long total = 0;
        for (var sala : resultados) {
            confirmadas += sala.confirmadas();
            canceladas += sala.canceladas();
            total += sala.total();
        }
        return new ReporteReservasResponse(desde, hasta, salaId, confirmadas, canceladas, total, resultados);
    }
}
