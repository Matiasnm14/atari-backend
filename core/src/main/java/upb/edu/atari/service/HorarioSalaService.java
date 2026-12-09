package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.HorarioSalaRequest;
import upb.edu.atari.repository.dto.HorarioSalaResponse;
import upb.edu.atari.repository.dto.HorarioSalasRequest;
import upb.edu.atari.repository.dto.HorarioSalasResponse;
import upb.edu.atari.repository.entity.HorarioSala;
import upb.edu.atari.repository.repos.HorarioSalaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.IntervaloCatalogoInvalidoException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class HorarioSalaService {
    private final HorarioSalaRepository repository;
    private final CalendarioSalaService calendario;

    public HorarioSalaService(HorarioSalaRepository repository, CalendarioSalaService calendario) {
        this.repository = repository;
        this.calendario = calendario;
    }

    @Transactional(readOnly = true)
    public List<HorarioSalaResponse> listar(UUID salaId) {
        return repository.listarPorSala(salaId).stream().map(HorarioSalaResponse::new).toList();
    }

    public HorarioSalaResponse crear(HorarioSalaRequest datos) {
        calendario.bloquearSalas(datos.salaId());
        var entity = horarioPropuesto(datos);
        repository.crear(entity);
        return new HorarioSalaResponse(entity);
    }

    public HorarioSalasResponse crearParaSalas(HorarioSalasRequest datos) {
        validarHorario(datos.diaSemana(), datos.fechaInicio(), datos.fechaFin(), datos.abre(), datos.cierra());
        calendario.bloquearSalas(datos.salaIds().toArray(UUID[]::new));
        var existentes = repository.salasConHorario(datos.salaIds(), datos.diaSemana(), datos.fechaInicio(),
                datos.fechaFin(), datos.abre(), datos.cierra());
        for (var id : datos.salaIds()) {
            if (!existentes.contains(id)) {
                repository.crear(new HorarioSala(id, datos.diaSemana(), datos.fechaInicio(), datos.fechaFin(),
                        datos.abre(), datos.cierra()));
            }
        }
        return new HorarioSalasResponse(datos.salaIds().size() - existentes.size(), existentes.size());
    }

    @Transactional(readOnly = true)
    public HorarioSalaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new HorarioSalaResponse(entity);
    }

    public HorarioSalaResponse actualizar(UUID id, HorarioSalaRequest datos, Set<UUID> reservasAceptadas) {
        UUID salaAnterior = repository.buscarSalaId(id)
                .orElseThrow(RecursoNoEncontradoException::new);
        calendario.bloquearSalas(salaAnterior, datos.salaId());
        var entity = obtenerBloqueado(id, salaAnterior);
        calendario.advertirCambioDeHorario(salaAnterior, entity, horarioPropuesto(datos), reservasAceptadas);
        entity.actualizar(
                datos.salaId(),
                datos.diaSemana(),
                datos.fechaInicio(),
                datos.fechaFin(),
                datos.abre(),
                datos.cierra()
        );
        return new HorarioSalaResponse(entity);
    }

    public void eliminar(UUID id, Set<UUID> reservasAceptadas) {
        UUID salaId = repository.buscarSalaId(id).orElseThrow(RecursoNoEncontradoException::new);
        calendario.bloquearSalas(salaId);
        var entity = obtenerBloqueado(id, salaId);
        calendario.advertirCambioDeHorario(salaId, entity, null, reservasAceptadas);
        repository.eliminar(entity);
    }

    private HorarioSala obtenerBloqueado(UUID id, UUID salaEsperada) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        if (!salaEsperada.equals(entity.getSalaId())) {
            throw new ConflictoCatalogoException("CATALOGO_MODIFICADO", "El horario cambió. Recarga el catálogo.");
        }
        return entity;
    }

    private HorarioSala horarioPropuesto(HorarioSalaRequest datos) {
        validarHorario(datos.diaSemana(), datos.fechaInicio(), datos.fechaFin(), datos.abre(), datos.cierra());
        return new HorarioSala(datos.salaId(), datos.diaSemana(), datos.fechaInicio(), datos.fechaFin(),
                datos.abre(), datos.cierra());
    }

    private void validarHorario(Short diaSemana, LocalDate fechaInicio, LocalDate fechaFin,
                                LocalTime abre, LocalTime cierra) {
        if (!abre.isBefore(cierra)) {
            throw new IntervaloCatalogoInvalidoException();
        }
        boolean semanal = diaSemana != null && fechaInicio == null && fechaFin == null;
        boolean porFechas = diaSemana == null && fechaInicio != null && fechaFin != null && !fechaFin.isBefore(fechaInicio);
        if (!semanal && !porFechas) {
            throw new IntervaloCatalogoInvalidoException(
                    "Elige un día semanal o un rango con fecha final igual o posterior a la inicial.");
        }
    }
}
