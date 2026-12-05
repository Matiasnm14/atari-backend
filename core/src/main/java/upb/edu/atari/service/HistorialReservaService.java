package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.HistorialReservaRequest;
import upb.edu.atari.repository.dto.HistorialReservaResponse;
import upb.edu.atari.repository.entity.HistorialReserva;
import upb.edu.atari.repository.repos.HistorialReservaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.UUID;

@Service
@Transactional
public class HistorialReservaService {
    private final HistorialReservaRepository repository;

    public HistorialReservaService(HistorialReservaRepository repository) {
        this.repository = repository;
    }

    public HistorialReservaResponse crear(HistorialReservaRequest datos) {
        var entity = new HistorialReserva(
                datos.reservaId(),
                datos.actorId(),
                datos.accion(),
                datos.motivo(),
                datos.antes(),
                datos.despues()
        );
        repository.crear(entity);
        return new HistorialReservaResponse(entity);
    }

    @Transactional(readOnly = true)
    public HistorialReservaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new HistorialReservaResponse(entity);
    }

    public HistorialReservaResponse actualizar(UUID id, HistorialReservaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.reservaId(),
                datos.actorId(),
                datos.accion(),
                datos.motivo(),
                datos.antes(),
                datos.despues()
        );
        return new HistorialReservaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
