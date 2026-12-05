package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.SalaEquipamientoCreacionRequest;
import upb.edu.atari.repository.dto.SalaEquipamientoRequest;
import upb.edu.atari.repository.dto.SalaEquipamientoResponse;
import upb.edu.atari.repository.entity.SalaEquipamiento;
import upb.edu.atari.repository.entityid.SalaEquipamientoId;
import upb.edu.atari.repository.repos.SalaEquipamientoRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class SalaEquipamientoService {
    private final SalaEquipamientoRepository repository;

    public SalaEquipamientoService(SalaEquipamientoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<SalaEquipamientoResponse> listar(UUID salaId) {
        return repository.listarPorSala(salaId).stream().map(SalaEquipamientoResponse::new).toList();
    }

    public SalaEquipamientoResponse crear(SalaEquipamientoCreacionRequest datos) {
        var entity = new SalaEquipamiento(
                new SalaEquipamientoId(datos.salaId(), datos.equipamientoId()),
                Objects.requireNonNullElse(datos.cantidad(), 1)
        );
        repository.crear(entity);
        return new SalaEquipamientoResponse(entity);
    }

    @Transactional(readOnly = true)
    public SalaEquipamientoResponse obtener(UUID salaId, UUID equipamientoId) {
        var id = new SalaEquipamientoId(salaId, equipamientoId);
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new SalaEquipamientoResponse(entity);
    }

    public SalaEquipamientoResponse actualizar(UUID salaId, UUID equipamientoId, SalaEquipamientoRequest datos) {
        var id = new SalaEquipamientoId(salaId, equipamientoId);
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                Objects.requireNonNullElse(datos.cantidad(), 1)
        );
        return new SalaEquipamientoResponse(entity);
    }

    public void eliminar(UUID salaId, UUID equipamientoId) {
        var id = new SalaEquipamientoId(salaId, equipamientoId);
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
