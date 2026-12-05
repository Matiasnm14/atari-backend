package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.SuspensionEstudianteRequest;
import upb.edu.atari.repository.dto.SuspensionEstudianteResponse;
import upb.edu.atari.repository.entity.SuspensionEstudiante;
import upb.edu.atari.repository.repos.SuspensionEstudianteRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.UUID;

@Service
@Transactional
public class SuspensionEstudianteService {
    private final SuspensionEstudianteRepository repository;

    public SuspensionEstudianteService(SuspensionEstudianteRepository repository) {
        this.repository = repository;
    }

    public SuspensionEstudianteResponse crear(SuspensionEstudianteRequest datos) {
        var entity = new SuspensionEstudiante(
                datos.estudianteId(),
                datos.aplicadaPor(),
                datos.motivo(),
                datos.inicio(),
                datos.fin(),
                datos.levantadaEn(),
                datos.levantadaPor(),
                datos.motivoLevantamiento()
        );
        repository.crear(entity);
        return new SuspensionEstudianteResponse(entity);
    }

    @Transactional(readOnly = true)
    public SuspensionEstudianteResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new SuspensionEstudianteResponse(entity);
    }

    public SuspensionEstudianteResponse actualizar(UUID id, SuspensionEstudianteRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.estudianteId(),
                datos.aplicadaPor(),
                datos.motivo(),
                datos.inicio(),
                datos.fin(),
                datos.levantadaEn(),
                datos.levantadaPor(),
                datos.motivoLevantamiento()
        );
        return new SuspensionEstudianteResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
