package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.UsuarioUniversitarioRequest;
import upb.edu.atari.repository.dto.UsuarioUniversitarioResponse;
import upb.edu.atari.repository.entity.UsuarioUniversitario;
import upb.edu.atari.repository.repos.UsuarioUniversitarioRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class UsuarioUniversitarioService {
    private final UsuarioUniversitarioRepository repository;

    public UsuarioUniversitarioService(UsuarioUniversitarioRepository repository) {
        this.repository = repository;
    }

    public UsuarioUniversitarioResponse crear(UsuarioUniversitarioRequest datos) {
        var entity = new UsuarioUniversitario(
                datos.codigoUniversitario(),
                datos.nombreCompleto(),
                Objects.requireNonNullElse(datos.esGestor(), false),
                Objects.requireNonNullElse(datos.activo(), true)
        );
        repository.crear(entity);
        return new UsuarioUniversitarioResponse(entity);
    }

    @Transactional(readOnly = true)
    public UsuarioUniversitarioResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new UsuarioUniversitarioResponse(entity);
    }

    public UsuarioUniversitarioResponse actualizar(UUID id, UsuarioUniversitarioRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.codigoUniversitario(),
                datos.nombreCompleto(),
                Objects.requireNonNullElse(datos.esGestor(), false),
                Objects.requireNonNullElse(datos.activo(), true)
        );
        return new UsuarioUniversitarioResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
