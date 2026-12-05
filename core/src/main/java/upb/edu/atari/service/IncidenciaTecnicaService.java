package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.IncidenciaTecnicaRequest;
import upb.edu.atari.repository.dto.IncidenciaTecnicaResponse;
import upb.edu.atari.repository.entity.IncidenciaTecnica;
import upb.edu.atari.repository.repos.IncidenciaTecnicaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.UUID;

@Service
@Transactional
public class IncidenciaTecnicaService {
    private final IncidenciaTecnicaRepository repository;

    public IncidenciaTecnicaService(IncidenciaTecnicaRepository repository) {
        this.repository = repository;
    }

    public IncidenciaTecnicaResponse crear(IncidenciaTecnicaRequest datos) {
        var entity = new IncidenciaTecnica(
                datos.codigoCorrelacion(),
                datos.reservaId(),
                datos.operacion(),
                datos.codigoError(),
                datos.detalleSeguro()
        );
        repository.crear(entity);
        return new IncidenciaTecnicaResponse(entity);
    }

    @Transactional(readOnly = true)
    public IncidenciaTecnicaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new IncidenciaTecnicaResponse(entity);
    }

    public IncidenciaTecnicaResponse actualizar(UUID id, IncidenciaTecnicaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.codigoCorrelacion(),
                datos.reservaId(),
                datos.operacion(),
                datos.codigoError(),
                datos.detalleSeguro()
        );
        return new IncidenciaTecnicaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
