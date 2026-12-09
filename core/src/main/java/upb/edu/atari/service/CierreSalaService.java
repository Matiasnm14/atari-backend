package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.CierreSalaRequest;
import upb.edu.atari.repository.dto.CierreSalaResponse;
import upb.edu.atari.repository.dto.CierresSalaRequest;
import upb.edu.atari.repository.dto.CierresSalaResponse;
import upb.edu.atari.repository.entity.CierreSala;
import upb.edu.atari.repository.repos.CierreSalaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class CierreSalaService {
    private final CierreSalaRepository repository;
    private final CalendarioSalaService calendario;

    public CierreSalaService(CierreSalaRepository repository, CalendarioSalaService calendario) {
        this.repository = repository;
        this.calendario = calendario;
    }

    @Transactional(readOnly = true)
    public List<CierreSalaResponse> listar(UUID salaId) {
        return repository.listarPorSala(salaId).stream().map(CierreSalaResponse::new).toList();
    }

    public CierreSalaResponse crear(CierreSalaRequest datos, UUID gestorId, Set<UUID> reservasAceptadas) {
        calendario.bloquearSalas(datos.salaId());
        calendario.advertirCierre(Set.of(datos.salaId()), datos.inicio(), datos.fin(), reservasAceptadas);
        var entity = new CierreSala(
                datos.salaId(),
                datos.inicio(),
                datos.fin(),
                datos.motivo(),
                gestorId
        );
        repository.crear(entity);
        return new CierreSalaResponse(entity);
    }

    public CierresSalaResponse crearParaSalas(CierresSalaRequest datos, UUID gestorId, Set<UUID> reservasAceptadas) {
        calendario.bloquearSalas(datos.salaIds().toArray(UUID[]::new));
        var existentes = repository.salasConCierre(datos.salaIds(), datos.inicio(), datos.fin(), datos.motivo());
        var pendientes = new HashSet<>(datos.salaIds());
        pendientes.removeAll(existentes);
        calendario.advertirCierre(pendientes, datos.inicio(), datos.fin(), reservasAceptadas);
        for (var id : pendientes) {
            repository.crear(new CierreSala(id, datos.inicio(), datos.fin(), datos.motivo(), gestorId));
        }
        return new CierresSalaResponse(pendientes.size(), existentes.size());
    }

    @Transactional(readOnly = true)
    public CierreSalaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new CierreSalaResponse(entity);
    }

    public CierreSalaResponse actualizar(UUID id, CierreSalaRequest datos, Set<UUID> reservasAceptadas) {
        UUID salaAnterior = repository.buscarSalaId(id)
                .orElseThrow(RecursoNoEncontradoException::new);
        calendario.bloquearSalas(salaAnterior, datos.salaId());
        var entity = obtenerBloqueado(id, salaAnterior);
        if (!salaAnterior.equals(datos.salaId()) || datos.inicio().isBefore(entity.getInicio())
                || datos.fin().isAfter(entity.getFin())) {
            calendario.advertirCierre(Set.of(datos.salaId()), datos.inicio(), datos.fin(), reservasAceptadas);
        }
        entity.actualizar(
                datos.salaId(),
                datos.inicio(),
                datos.fin(),
                datos.motivo(),
                entity.getRegistradoPor()
        );
        return new CierreSalaResponse(entity);
    }

    public void eliminar(UUID id) {
        UUID salaId = repository.buscarSalaId(id).orElseThrow(RecursoNoEncontradoException::new);
        calendario.bloquearSalas(salaId);
        repository.eliminar(obtenerBloqueado(id, salaId));
    }

    private CierreSala obtenerBloqueado(UUID id, UUID salaEsperada) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        if (!salaEsperada.equals(entity.getSalaId())) {
            throw new ConflictoCatalogoException("CATALOGO_MODIFICADO", "El cierre cambió. Recarga el catálogo.");
        }
        return entity;
    }
}
