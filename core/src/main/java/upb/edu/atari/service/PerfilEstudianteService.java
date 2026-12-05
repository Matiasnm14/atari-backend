package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.PerfilEstudianteCreacionRequest;
import upb.edu.atari.repository.dto.PerfilEstudianteRequest;
import upb.edu.atari.repository.dto.PerfilEstudianteResponse;
import upb.edu.atari.repository.entity.PerfilEstudiante;
import upb.edu.atari.repository.enums.EstadoHabilitacion;
import upb.edu.atari.repository.repos.PerfilEstudianteRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class PerfilEstudianteService {
    private final PerfilEstudianteRepository repository;

    public PerfilEstudianteService(PerfilEstudianteRepository repository) {
        this.repository = repository;
    }

    public PerfilEstudianteResponse crear(PerfilEstudianteCreacionRequest datos) {
        var entity = new PerfilEstudiante(
                datos.usuarioId(),
                Objects.requireNonNullElse(datos.habilitacion(), EstadoHabilitacion.pendiente),
                datos.verificadoEn()
        );
        repository.crear(entity);
        return new PerfilEstudianteResponse(entity);
    }

    @Transactional(readOnly = true)
    public PerfilEstudianteResponse obtener(UUID usuarioId) {
        var entity = repository.buscar(usuarioId, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new PerfilEstudianteResponse(entity);
    }

    public PerfilEstudianteResponse actualizar(UUID usuarioId, PerfilEstudianteRequest datos) {
        var entity = repository.buscar(usuarioId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                Objects.requireNonNullElse(datos.habilitacion(), EstadoHabilitacion.pendiente),
                datos.verificadoEn()
        );
        return new PerfilEstudianteResponse(entity);
    }

    public void eliminar(UUID usuarioId) {
        var entity = repository.buscar(usuarioId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
