package upb.edu.atari.service;

import org.springframework.stereotype.Service;
import upb.edu.atari.repository.entity.PoliticaReserva;
import upb.edu.atari.repository.enums.PeriodoCupo;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.service.exception.LimiteReservaException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;

import static upb.edu.atari.service.CalendarioSalaService.ZONA_HORARIA;

@Service
public class LimitesReservaService {
    private final ReservaRepository reservas;

    public LimitesReservaService(ReservaRepository reservas) {
        this.reservas = reservas;
    }

    public void validar(PoliticaReserva politica, UUID estudianteId, Instant inicio, Instant fin, Instant ahora,
                        UUID reservaExcluida) {
        var duracionMaxima = politica.getDuracionMaxMin();
        if (duracionMaxima != null && Duration.between(inicio, fin).compareTo(Duration.ofMinutes(duracionMaxima)) > 0) {
            throw new LimiteReservaException("DURACION_MAXIMA_EXCEDIDA",
                    "El máximo de minutos por reserva es %d.".formatted(duracionMaxima));
        }
        var minima = politica.getAnticipacionMinimaMin();
        var maxima = politica.getAnticipacionMaximaMin();
        var anticipacion = Duration.between(ahora, inicio);
        if (minima != null && anticipacion.compareTo(Duration.ofMinutes(minima)) < 0) {
            throw new LimiteReservaException("ANTICIPACION_MINIMA_NO_CUMPLIDA",
                    "La anticipación mínima en minutos es %d. Elige un horario posterior.".formatted(minima));
        }
        if (maxima != null && anticipacion.compareTo(Duration.ofMinutes(maxima)) > 0) {
            throw new LimiteReservaException("ANTICIPACION_MAXIMA_EXCEDIDA",
                    "La anticipación máxima en minutos es %d. Elige un horario más cercano.".formatted(maxima));
        }
        var maximoPendientes = politica.getMaxReservasSimultaneas();
        if (maximoPendientes != null
                && reservas.contarConfirmadasPendientes(estudianteId, ahora, reservaExcluida) >= maximoPendientes) {
            throw new LimiteReservaException("CUPO_SIMULTANEO_AGOTADO",
                    "Alcanzaste el máximo de reservas confirmadas pendientes o en curso (%d).".formatted(maximoPendientes));
        }
        validarCupoPorPeriodo(politica, estudianteId, inicio, reservaExcluida);
    }

    private void validarCupoPorPeriodo(PoliticaReserva politica, UUID estudianteId, Instant inicio, UUID reservaExcluida) {
        var maximo = politica.getMaxReservasPorPeriodo();
        if (maximo == null) {
            return;
        }
        var periodo = politica.getPeriodo();
        var fecha = inicio.atZone(ZONA_HORARIA).toLocalDate();
        var desde = switch (periodo) {
            case dia -> fecha;
            case semana -> fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case mes -> fecha.withDayOfMonth(1);
        };
        var hasta = switch (periodo) {
            case dia -> desde.plusDays(1);
            case semana -> desde.plusWeeks(1);
            case mes -> desde.plusMonths(1);
        };
        if (reservas.contarConfirmadasEnPeriodo(estudianteId, desde.atStartOfDay(ZONA_HORARIA).toInstant(),
                hasta.atStartOfDay(ZONA_HORARIA).toInstant(), reservaExcluida) >= maximo) {
            var nombre = periodo == PeriodoCupo.dia ? "día" : periodo.name();
            throw new LimiteReservaException("CUPO_PERIODO_AGOTADO",
                    "Alcanzaste el máximo de reservas confirmadas por %s (%d).".formatted(nombre, maximo));
        }
    }
}
