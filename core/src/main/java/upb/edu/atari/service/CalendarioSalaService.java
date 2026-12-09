package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Franja;
import upb.edu.atari.repository.entity.HorarioSala;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.repos.CierreSalaRepository;
import upb.edu.atari.repository.repos.HorarioSalaRepository;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.repository.repos.SalaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.IntervaloCatalogoInvalidoException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;
import upb.edu.atari.service.exception.ReservasAfectadasException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;

import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.LIBRE;
import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.NO_HABILITADA;
import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.OCUPADA;

@Service
@Transactional(readOnly = true)
public class CalendarioSalaService {
    static final ZoneId ZONA_HORARIA = ZoneId.of("America/La_Paz");

    private final SalaRepository salas;
    private final HorarioSalaRepository horarios;
    private final CierreSalaRepository cierres;
    private final ReservaRepository reservas;

    public CalendarioSalaService(SalaRepository salas, HorarioSalaRepository horarios,
                                 CierreSalaRepository cierres, ReservaRepository reservas) {
        this.salas = salas;
        this.horarios = horarios;
        this.cierres = cierres;
        this.reservas = reservas;
    }

    public DisponibilidadSalaResponse disponibilidad(UUID salaId, LocalDate fecha) {
        return disponibilidad(salaId, fecha, null);
    }

    public DisponibilidadSalaResponse disponibilidad(UUID salaId, LocalDate fecha, UUID reservaExcluida) {
        var sala = salas.buscar(salaId, LockModeType.NONE).orElseThrow(RecursoNoEncontradoException::new);
        var inicio = fecha.atStartOfDay(ZONA_HORARIA).toInstant();
        var fin = fecha.plusDays(1).atStartOfDay(ZONA_HORARIA).toInstant();
        if (!sala.getHabilitada()) {
            return new DisponibilidadSalaResponse(salaId, fecha, List.of(new Franja(inicio, fin, NO_HABILITADA)));
        }

        var aperturas = aperturasDelDia(horarios.listarPorSala(salaId), fecha);
        var bloqueos = cierres.buscarSolapados(salaId, inicio, fin).stream()
                .map(cierre -> new Intervalo(cierre.getInicio(), cierre.getFin())).toList();
        var ocupaciones = reservas.buscarConfirmadasSolapadas(salaId, inicio, fin, reservaExcluida).stream()
                .map(reserva -> new Intervalo(reserva.getInicio(), reserva.getFin())).toList();

        var limites = new TreeSet<>(List.of(inicio, fin));
        Stream.of(aperturas, bloqueos, ocupaciones).flatMap(List::stream).forEach(intervalo -> {
            limites.add(intervalo.inicio().isBefore(inicio) ? inicio : intervalo.inicio());
            limites.add(intervalo.fin().isAfter(fin) ? fin : intervalo.fin());
        });

        var franjas = new ArrayList<Franja>();
        Instant desde = limites.removeFirst();
        for (Instant hasta : limites) {
            var estado = !contiene(aperturas, desde) || contiene(bloqueos, desde) ? NO_HABILITADA
                    : contiene(ocupaciones, desde) ? OCUPADA : LIBRE;
            if (!franjas.isEmpty() && franjas.getLast().estado() == estado) {
                desde = franjas.removeLast().inicio();
            }
            franjas.add(new Franja(desde, hasta, estado));
            desde = hasta;
        }
        return new DisponibilidadSalaResponse(salaId, fecha, List.copyOf(franjas));
    }

    @Transactional
    public void exigirFranjaHabilitada(UUID salaId, Instant inicio, Instant fin) {
        if (!inicio.isBefore(fin)) {
            throw new IntervaloCatalogoInvalidoException();
        }
        var sala = salas.buscar(salaId, LockModeType.PESSIMISTIC_READ)
                .orElseThrow(RecursoNoEncontradoException::new);
        if (!sala.getHabilitada() || !cubre(horarios.listarPorSala(salaId), inicio, fin)
                || !cierres.buscarSolapados(salaId, inicio, fin).isEmpty()) {
            throw new ConflictoCatalogoException("SALA_NO_DISPONIBLE", "La sala no está habilitada para toda la franja.");
        }
    }

    @Transactional
    public void bloquearSalas(UUID... ids) {
        Stream.of(ids).distinct().sorted().forEach(id ->
                salas.buscar(id, LockModeType.PESSIMISTIC_WRITE).orElseThrow(RecursoNoEncontradoException::new));
    }

    public void advertirDeshabilitacion(UUID salaId, Set<UUID> aceptadas) {
        exigirAceptacion(reservas.buscarConfirmadasDesde(salaId, Instant.now()), aceptadas);
    }

    public void advertirCambioDeHorario(UUID salaId, HorarioSala anterior, HorarioSala nuevo, Set<UUID> aceptadas) {
        var vigentes = horarios.listarPorSala(salaId);
        var previstos = new ArrayList<>(vigentes.stream()
                .filter(horario -> !anterior.getId().equals(horario.getId()))
                .toList());
        if (nuevo != null && salaId.equals(nuevo.getSalaId())) {
            previstos.add(nuevo);
        }
        var afectadas = reservas.buscarConfirmadasDesde(salaId, Instant.now()).stream()
                .filter(reserva -> cubre(vigentes, reserva.getInicio(), reserva.getFin())
                        && !cubre(previstos, reserva.getInicio(), reserva.getFin()))
                .toList();
        exigirAceptacion(afectadas, aceptadas);
    }

    public void advertirCierre(Set<UUID> salaIds, Instant inicio, Instant fin, Set<UUID> aceptadas) {
        if (!inicio.isBefore(fin)) {
            throw new IntervaloCatalogoInvalidoException();
        }
        Instant ahora = Instant.now();
        Instant desde = inicio.isBefore(ahora) ? ahora : inicio;
        if (desde.isBefore(fin)) {
            var afectadas = salaIds.stream()
                    .flatMap(id -> reservas.buscarConfirmadasSolapadas(id, desde, fin).stream())
                    .sorted(Comparator.comparing(Reserva::getInicio).thenComparing(Reserva::getId))
                    .toList();
            exigirAceptacion(afectadas, aceptadas);
        }
    }

    private void exigirAceptacion(List<Reserva> afectadas, Set<UUID> aceptadas) {
        if (afectadas.stream().anyMatch(reserva -> aceptadas == null || !aceptadas.contains(reserva.getId()))) {
            throw new ReservasAfectadasException(afectadas);
        }
    }

    private boolean cubre(List<HorarioSala> horarios, Instant inicio, Instant fin) {
        if (!inicio.isBefore(fin)) {
            return false;
        }
        var fecha = inicio.atZone(ZONA_HORARIA).toLocalDate();
        var cubiertoHasta = inicio;
        for (var apertura : aperturasDelDia(horarios, fecha)) {
            if (apertura.inicio().isAfter(cubiertoHasta)) {
                break;
            }
            if (apertura.fin().isAfter(cubiertoHasta)) {
                cubiertoHasta = apertura.fin();
                if (!cubiertoHasta.isBefore(fin)) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<Intervalo> aperturasDelDia(List<HorarioSala> horarios, LocalDate fecha) {
        return horarios.stream()
                .filter(horario -> horario.aplicaEn(fecha))
                .map(horario -> new Intervalo(
                        fecha.atTime(horario.getAbre()).atZone(ZONA_HORARIA).toInstant(),
                        fecha.atTime(horario.getCierra()).atZone(ZONA_HORARIA).toInstant()
                ))
                .sorted(Comparator.comparing(Intervalo::inicio))
                .toList();
    }

    private boolean contiene(List<Intervalo> intervalos, Instant hora) {
        return intervalos.stream().anyMatch(intervalo ->
                !hora.isBefore(intervalo.inicio()) && hora.isBefore(intervalo.fin()));
    }

    private record Intervalo(Instant inicio, Instant fin) {
    }
}
