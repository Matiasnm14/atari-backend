package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.CierreSalaRequest;
import upb.edu.atari.repository.dto.CierreSalaResponse;
import upb.edu.atari.repository.entity.CierreSala;
import upb.edu.atari.repository.repos.CierreSalaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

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
        calendario.advertirCierre(datos.salaId(), datos.inicio(), datos.fin(), reservasAceptadas);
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
            calendario.advertirCierre(datos.salaId(), datos.inicio(), datos.fin(), reservasAceptadas);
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
