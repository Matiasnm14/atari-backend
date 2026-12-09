package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import upb.edu.atari.repository.dto.ConfirmarReservaRequest;
import upb.edu.atari.repository.dto.ConstanciaReservaResponse;
import upb.edu.atari.repository.dto.HistorialReservaRequest;
import upb.edu.atari.repository.dto.HistorialReservaResponse;
import upb.edu.atari.repository.dto.ModificarReservaGestionRequest;
import upb.edu.atari.repository.dto.ReservaGestionResponse;
import upb.edu.atari.repository.dto.ReservaResponse;
import upb.edu.atari.repository.entity.PoliticaReserva;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.AccionReserva;
import upb.edu.atari.repository.enums.EstadoReserva;
import upb.edu.atari.repository.repos.PoliticaReservaRepository;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.FechaNoPermitidaException;
import upb.edu.atari.service.exception.IntervaloCatalogoInvalidoException;
import upb.edu.atari.service.exception.LimiteReservaException;
import upb.edu.atari.service.exception.PoliticaNoVigenteException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ReservaService {
    private final ReservaRepository repository;
    private final IdentidadService identidad;
    private final CalendarioSalaService calendario;
    private final PoliticaReservaRepository politicas;
    private final LimitesReservaService limites;
    private final HistorialReservaService historial;
    private final JsonMapper json;
    private final Clock reloj;

    public ReservaService(
            ReservaRepository repository, IdentidadService identidad, CalendarioSalaService calendario,
            PoliticaReservaRepository politicas, LimitesReservaService limites, HistorialReservaService historial,
            JsonMapper json, Clock reloj
    ) {
        this.repository = repository;
        this.identidad = identidad;
        this.calendario = calendario;
        this.politicas = politicas;
        this.limites = limites;
        this.historial = historial;
        this.json = json;
        this.reloj = reloj;
    }

    public ReservaResponse confirmar(UUID estudianteId, ConfirmarReservaRequest datos) {
        var solicitadaEn = reloj.instant();
        identidad.exigirHabilitacion(estudianteId);
        validarIntervalo(datos);
        calendario.bloquearSalas(datos.salaId());
        var politica = validarNuevaFranja(estudianteId, datos, solicitadaEn, null);
        return guardar(new Reserva(
                estudianteId, datos.salaId(), politica.getId(), datos.inicio(), datos.fin(), EstadoReserva.confirmada, null
        ));
    }

    public ReservaResponse cancelarPropia(UUID estudianteId, UUID reservaId) {
        identidad.exigirPerfilEstudianteActivo(estudianteId);
        var reserva = bloquearPropia(estudianteId, reservaId);
        calendario.bloquearSalas(reserva.getSalaId());
        var ahora = reloj.instant();
        validarPlazo(reserva, ahora, AccionReserva.cancelacion);
        return cancelar(reserva, estudianteId, ahora, null);
    }

    public ReservaResponse modificarPropia(UUID estudianteId, UUID reservaId, ConfirmarReservaRequest datos) {
        identidad.exigirHabilitacion(estudianteId);
        var reserva = bloquearPropia(estudianteId, reservaId);
        validarIntervalo(datos);
        calendario.bloquearSalas(reserva.getSalaId(), datos.salaId());
        var ahora = reloj.instant();
        validarPlazo(reserva, ahora, AccionReserva.modificacion);
        if (mismaFranja(reserva, datos)) {
            return new ReservaResponse(reserva);
        }
        return reprogramar(reserva, estudianteId, datos, ahora, null);
    }

    public ReservaResponse cancelarGestion(UUID gestorId, UUID reservaId, String motivo) {
        var reserva = bloquear(reservaId);
        calendario.bloquearSalas(reserva.getSalaId());
        var ahora = reloj.instant();
        validarIntervencion(reserva, ahora);
        return cancelar(reserva, gestorId, ahora, motivo.strip());
    }

    public ReservaResponse modificarGestion(UUID gestorId, UUID reservaId, ModificarReservaGestionRequest cambio) {
        var destino = new ConfirmarReservaRequest(cambio.salaId(), cambio.inicio(), cambio.fin());
        validarIntervalo(destino);
        // La habilitación y el cupo se bloquean antes de la reserva y las salas, igual que en el flujo estudiantil.
        var estudianteId = repository.buscarEstudianteId(reservaId).orElseThrow(RecursoNoEncontradoException::new);
        identidad.exigirHabilitacion(estudianteId);
        var reserva = bloquear(reservaId);
        calendario.bloquearSalas(reserva.getSalaId(), destino.salaId());
        var ahora = reloj.instant();
        validarIntervencion(reserva, ahora);
        if (mismaFranja(reserva, destino)) {
            throw new LimiteReservaException("RESERVA_SIN_CAMBIOS", "Elige otra sala, fecha u horario para reprogramar.");
        }
        return reprogramar(reserva, gestorId, destino, ahora, cambio.motivo().strip());
    }

    private ReservaResponse cancelar(Reserva reserva, UUID actorId, Instant ahora, String motivo) {
        var antes = new EstadoAuditado(reserva);
        reserva.actualizar(reserva.getEstudianteId(), reserva.getSalaId(), reserva.getPoliticaReservaId(), reserva.getInicio(),
                reserva.getFin(), EstadoReserva.cancelada, ahora);
        registrarCambio(actorId, reserva, AccionReserva.cancelacion, motivo, antes);
        return new ReservaResponse(reserva);
    }

    private ReservaResponse reprogramar(Reserva reserva, UUID actorId, ConfirmarReservaRequest datos, Instant ahora, String motivo) {
        var politica = validarNuevaFranja(reserva.getEstudianteId(), datos, ahora, reserva.getId());
        var antes = new EstadoAuditado(reserva);
        reserva.actualizar(reserva.getEstudianteId(), datos.salaId(), politica.getId(), datos.inicio(), datos.fin(),
                EstadoReserva.confirmada, null);
        registrarCambio(actorId, reserva, AccionReserva.modificacion, motivo, antes);
        return new ReservaResponse(reserva);
    }

    private PoliticaReserva validarNuevaFranja(UUID estudianteId, ConfirmarReservaRequest datos, Instant solicitadaEn,
                                               UUID reservaExcluida) {
        if (datos.inicio().isBefore(reloj.instant())) {
            throw new FechaNoPermitidaException("La franja ya comenzó. Selecciona un horario posterior.");
        }
        calendario.exigirFranjaHabilitada(datos.salaId(), datos.inicio(), datos.fin());
        if (!repository.buscarConfirmadasSolapadas(datos.salaId(), datos.inicio(), datos.fin(), reservaExcluida).isEmpty()) {
            throw new ConflictoCatalogoException("RESERVA_SOLAPADA", "El horario acaba de ocuparse. Elige otro.");
        }
        var politica = politicas.buscarVigente(solicitadaEn, LockModeType.PESSIMISTIC_READ)
                .orElseThrow(PoliticaNoVigenteException::new);
        limites.validar(politica, estudianteId, datos.inicio(), datos.fin(), solicitadaEn, reservaExcluida);
        return politica;
    }

    @Transactional(readOnly = true)
    public List<ReservaGestionResponse> listarGestion(UUID salaId, LocalDate fecha, EstadoReserva estado) {
        var zona = CalendarioSalaService.ZONA_HORARIA;
        var desde = fecha == null ? null : fecha.atStartOfDay(zona).toInstant();
        var hasta = fecha == null ? null : fecha.plusDays(1).atStartOfDay(zona).toInstant();
        return repository.listarGestion(salaId, desde, hasta, estado);
    }

    @Transactional(readOnly = true)
    public ReservaGestionResponse obtener(UUID id) {
        return repository.buscarGestion(id).orElseThrow(RecursoNoEncontradoException::new);
    }

    @Transactional(readOnly = true)
    public List<HistorialReservaResponse> listarHistorialGestion(UUID id) {
        repository.buscarEstudianteId(id).orElseThrow(RecursoNoEncontradoException::new);
        return historial.listarPorReserva(id);
    }

    @Transactional(readOnly = true)
    public List<ConstanciaReservaResponse> listarPropias(UUID estudianteId) {
        return repository.listarPropias(estudianteId);
    }

    @Transactional(readOnly = true)
    public ConstanciaReservaResponse obtenerConstanciaPropia(UUID estudianteId, UUID reservaId) {
        return repository.buscarConstanciaPropia(estudianteId, reservaId)
                .orElseThrow(RecursoNoEncontradoException::new);
    }

    private Reserva bloquear(UUID id) {
        return repository.buscar(id, LockModeType.PESSIMISTIC_WRITE).orElseThrow(RecursoNoEncontradoException::new);
    }

    private Reserva bloquearPropia(UUID estudianteId, UUID reservaId) {
        return repository.bloquearPropia(estudianteId, reservaId).orElseThrow(RecursoNoEncontradoException::new);
    }

    private void validarIntervalo(ConfirmarReservaRequest datos) {
        if (!datos.inicio().isBefore(datos.fin())) {
            throw new IntervaloCatalogoInvalidoException();
        }
    }

    private void validarPlazo(Reserva reserva, Instant ahora, AccionReserva accion) {
        exigirConfirmada(reserva);
        var politica = politicas.buscar(reserva.getPoliticaReservaId(), LockModeType.PESSIMISTIC_READ)
                .orElseThrow(RecursoNoEncontradoException::new);
        boolean cancelar = accion == AccionReserva.cancelacion;
        var plazo = cancelar ? politica.getPlazoCancelacionMin() : politica.getPlazoModificacionMin();
        if (!ahora.isBefore(reserva.getInicio())
                || (plazo != null && ahora.isAfter(reserva.getInicio().minus(plazo, ChronoUnit.MINUTES)))) {
            throw new LimiteReservaException(cancelar ? "PLAZO_CANCELACION_VENCIDO" : "PLAZO_MODIFICACION_VENCIDO",
                    cancelar ? "Ya pasó el plazo para cancelar esta reserva." : "Ya pasó el plazo para modificar esta reserva.");
        }
    }

    private void validarIntervencion(Reserva reserva, Instant ahora) {
        exigirConfirmada(reserva);
        if (!ahora.isBefore(reserva.getInicio())) {
            throw new FechaNoPermitidaException("Solo puedes intervenir sobre reservas que aún no comenzaron.");
        }
    }

    private void exigirConfirmada(Reserva reserva) {
        if (reserva.getEstado() != EstadoReserva.confirmada) {
            throw new ConflictoCatalogoException("RESERVA_CANCELADA", "La reserva ya fue cancelada.");
        }
    }

    private boolean mismaFranja(Reserva reserva, ConfirmarReservaRequest datos) {
        return reserva.getSalaId().equals(datos.salaId()) && reserva.getInicio().equals(datos.inicio())
                && reserva.getFin().equals(datos.fin());
    }

    private void registrarCambio(UUID actorId, Reserva reserva, AccionReserva accion, String motivo, EstadoAuditado antes) {
        historial.crear(new HistorialReservaRequest(reserva.getId(), actorId, accion, motivo,
                json.valueToTree(antes), json.valueToTree(new EstadoAuditado(reserva))));
    }

    private record EstadoAuditado(UUID salaId, UUID politicaReservaId, Instant inicio, Instant fin,
                                  EstadoReserva estado, Instant canceladaEn) {
        EstadoAuditado(Reserva reserva) {
            this(reserva.getSalaId(), reserva.getPoliticaReservaId(), reserva.getInicio(), reserva.getFin(),
                    reserva.getEstado(), reserva.getCanceladaEn());
        }
    }

    private ReservaResponse guardar(Reserva reserva) {
        repository.crear(reserva);
        return new ReservaResponse(reserva);
    }
}
