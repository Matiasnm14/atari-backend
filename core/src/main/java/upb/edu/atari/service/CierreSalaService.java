package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.CierreSalaRequest;
import upb.edu.atari.repository.dto.CierreSalaResponse;
import upb.edu.atari.repository.entity.CierreSala;
import upb.edu.atari.repository.repos.CierreSalaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.UUID;

@Service
@Transactional
public class CierreSalaService {
    private final CierreSalaRepository repository;

    public CierreSalaService(CierreSalaRepository repository) {
        this.repository = repository;
    }

    public CierreSalaResponse crear(CierreSalaRequest datos) {
        var entity = new CierreSala(
                datos.salaId(),
                datos.inicio(),
                datos.fin(),
                datos.motivo(),
                datos.registradoPor()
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

    public CierreSalaResponse actualizar(UUID id, CierreSalaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.salaId(),
                datos.inicio(),
                datos.fin(),
                datos.motivo(),
                datos.registradoPor()
        );
        return new CierreSalaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
