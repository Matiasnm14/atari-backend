package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.ConfirmarReservaRequest;
import upb.edu.atari.repository.dto.ConstanciaReservaResponse;
import upb.edu.atari.repository.dto.ReservaRequest;
import upb.edu.atari.repository.dto.ReservaResponse;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;
import upb.edu.atari.repository.repos.PoliticaReservaRepository;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.FechaNoPermitidaException;
import upb.edu.atari.service.exception.IntervaloCatalogoInvalidoException;
import upb.edu.atari.service.exception.PoliticaNoVigenteException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class ReservaService {
    private final ReservaRepository repository;
    private final IdentidadService identidad;
    private final CalendarioSalaService calendario;
    private final PoliticaReservaRepository politicas;
    private final LimitesReservaService limites;
    private final Clock reloj;

    public ReservaService(
            ReservaRepository repository, IdentidadService identidad, CalendarioSalaService calendario,
            PoliticaReservaRepository politicas, LimitesReservaService limites, Clock reloj
    ) {
        this.repository = repository;
        this.identidad = identidad;
        this.calendario = calendario;
        this.politicas = politicas;
        this.limites = limites;
        this.reloj = reloj;
    }

    public ReservaResponse confirmar(UUID estudianteId, ConfirmarReservaRequest datos) {
        var solicitadaEn = reloj.instant();
        identidad.exigirHabilitacion(estudianteId);
        if (!datos.inicio().isBefore(datos.fin())) {
            throw new IntervaloCatalogoInvalidoException();
        }
        calendario.bloquearSalas(datos.salaId());
        if (datos.inicio().isBefore(reloj.instant())) {
            throw new FechaNoPermitidaException("La franja ya comenzó. Selecciona un horario posterior.");
        }
        calendario.exigirFranjaHabilitada(datos.salaId(), datos.inicio(), datos.fin());
        if (!repository.buscarConfirmadasSolapadas(datos.salaId(), datos.inicio(), datos.fin()).isEmpty()) {
            throw new ConflictoCatalogoException("RESERVA_SOLAPADA", "El horario acaba de ocuparse. Elige otro.");
        }
        var politica = politicas.buscarVigente(solicitadaEn, LockModeType.PESSIMISTIC_READ)
                .orElseThrow(PoliticaNoVigenteException::new);
        limites.validar(politica, estudianteId, datos.inicio(), datos.fin(), solicitadaEn);
        return guardar(new Reserva(
                estudianteId, datos.salaId(), politica.getId(), datos.inicio(), datos.fin(), EstadoReserva.confirmada, null
        ));
    }

    public ReservaResponse crear(ReservaRequest datos) {
        var estado = Objects.requireNonNullElse(datos.estado(), EstadoReserva.confirmada);
        if (estado == EstadoReserva.confirmada) {
            identidad.exigirHabilitacion(datos.estudianteId());
            calendario.exigirFranjaHabilitada(datos.salaId(), datos.inicio(), datos.fin());
        }
        return guardar(new Reserva(
                datos.estudianteId(),
                datos.salaId(),
                datos.politicaReservaId(),
                datos.inicio(),
                datos.fin(),
                estado,
                datos.canceladaEn()
        ));
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new ReservaResponse(entity);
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

    public ReservaResponse actualizar(UUID id, ReservaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        var estado = Objects.requireNonNullElse(datos.estado(), EstadoReserva.confirmada);
        if (estado == EstadoReserva.confirmada) {
            identidad.exigirHabilitacion(datos.estudianteId());
            calendario.exigirFranjaHabilitada(datos.salaId(), datos.inicio(), datos.fin());
        }
        entity.actualizar(
                datos.estudianteId(),
                datos.salaId(),
                datos.politicaReservaId(),
                datos.inicio(),
                datos.fin(),
                estado,
                datos.canceladaEn()
        );
        return new ReservaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }

    private ReservaResponse guardar(Reserva reserva) {
        repository.crear(reserva);
        return new ReservaResponse(reserva);
    }
}
