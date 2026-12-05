package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.EquipamientoRequest;
import upb.edu.atari.repository.dto.EquipamientoResponse;
import upb.edu.atari.repository.entity.Equipamiento;
import upb.edu.atari.repository.repos.EquipamientoRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class EquipamientoService {
    private final EquipamientoRepository repository;

    public EquipamientoService(EquipamientoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<EquipamientoResponse> listar() {
        return repository.listar().stream().map(EquipamientoResponse::new).toList();
    }

    public EquipamientoResponse crear(EquipamientoRequest datos) {
        var entity = new Equipamiento(
                datos.nombre()
        );
        repository.crear(entity);
        return new EquipamientoResponse(entity);
    }

    @Transactional(readOnly = true)
    public EquipamientoResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new EquipamientoResponse(entity);
    }

    public EquipamientoResponse actualizar(UUID id, EquipamientoRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.nombre()
        );
        return new EquipamientoResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
