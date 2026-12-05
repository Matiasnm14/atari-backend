package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.HorarioSalaRequest;
import upb.edu.atari.repository.dto.HorarioSalaResponse;
import upb.edu.atari.repository.entity.HorarioSala;
import upb.edu.atari.repository.repos.HorarioSalaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.UUID;

@Service
@Transactional
public class HorarioSalaService {
    private final HorarioSalaRepository repository;

    public HorarioSalaService(HorarioSalaRepository repository) {
        this.repository = repository;
    }

    public HorarioSalaResponse crear(HorarioSalaRequest datos) {
        var entity = new HorarioSala(
                datos.salaId(),
                datos.diaSemana(),
                datos.abre(),
                datos.cierra()
        );
        repository.crear(entity);
        return new HorarioSalaResponse(entity);
    }

    @Transactional(readOnly = true)
    public HorarioSalaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new HorarioSalaResponse(entity);
    }

    public HorarioSalaResponse actualizar(UUID id, HorarioSalaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.salaId(),
                datos.diaSemana(),
                datos.abre(),
                datos.cierra()
        );
        return new HorarioSalaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
