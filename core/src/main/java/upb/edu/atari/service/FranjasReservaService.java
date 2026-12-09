package upb.edu.atari.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Franja;
import upb.edu.atari.service.exception.FechaNoPermitidaException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.LIBRE;
import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.NO_HABILITADA;

@Service
public class FranjasReservaService {
    private final CalendarioSalaService calendario;
    private final PoliticaReservaService politicas;
    private final Clock reloj;
    private final Duration duracion;

    public FranjasReservaService(CalendarioSalaService calendario, PoliticaReservaService politicas, Clock reloj,
                                 @Value("${atari.disponibilidad.duracion-franja-minutos}") int minutos) {
        if (minutos < 1 || minutos > 1440) {
            throw new IllegalArgumentException("La duración de las franjas debe estar entre 1 y 1440 minutos.");
        }
        this.calendario = calendario;
        this.politicas = politicas;
        this.reloj = reloj;
        this.duracion = Duration.ofMinutes(minutos);
    }

    public DisponibilidadSalaResponse consultar(UUID salaId, LocalDate fecha, UUID reservaExcluida) {
        var ahora = reloj.instant();
        if (fecha.isBefore(ahora.atZone(CalendarioSalaService.ZONA_HORARIA).toLocalDate())) {
            throw new FechaNoPermitidaException("Selecciona hoy o una fecha posterior para reservar.");
        }

        var maxima = politicas.duracionMaximaVigente(ahora);
        var bloque = maxima == null ? duracion : Duration.ofMinutes(Math.min(duracion.toMinutes(), maxima));
        var franjas = new ArrayList<Franja>();
        for (var tramo : calendario.disponibilidad(salaId, fecha, reservaExcluida).franjas()) {
            if (tramo.estado() != LIBRE) {
                agregar(franjas, tramo);
            } else {
                dividirTramoLibre(franjas, tramo, ahora, bloque);
            }
        }
        return new DisponibilidadSalaResponse(salaId, fecha, List.copyOf(franjas), maxima);
    }

    private void dividirTramoLibre(List<Franja> franjas, Franja tramo, Instant ahora, Duration bloque) {
        var inicio = tramo.inicio();
        for (var fin = inicio.plus(bloque); !fin.isAfter(tramo.fin()); fin = fin.plus(bloque)) {
            var estado = inicio.isBefore(ahora) ? NO_HABILITADA : LIBRE;
            agregar(franjas, new Franja(inicio, fin, estado));
            inicio = fin;
        }
        if (inicio.isBefore(tramo.fin())) {
            agregar(franjas, new Franja(inicio, tramo.fin(), NO_HABILITADA));
        }
    }

    private void agregar(List<Franja> franjas, Franja franja) {
        if (franja.estado() != LIBRE && !franjas.isEmpty() && franjas.getLast().estado() == franja.estado()) {
            var anterior = franjas.removeLast();
            franjas.add(new Franja(anterior.inicio(), franja.fin(), franja.estado()));
        } else {
            franjas.add(franja);
        }
    }
}
