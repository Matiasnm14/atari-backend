package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.SalaRequest;
import upb.edu.atari.repository.dto.SalaResponse;
import upb.edu.atari.repository.entity.Sala;
import upb.edu.atari.repository.repos.SalaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class SalaService {
    private final SalaRepository repository;
    private final CalendarioSalaService calendario;

    public SalaService(SalaRepository repository, CalendarioSalaService calendario) {
        this.repository = repository;
        this.calendario = calendario;
    }

    @Transactional(readOnly = true)
    public List<SalaResponse> listar() {
        return repository.listar().stream().map(SalaResponse::new).toList();
    }

    public SalaResponse crear(SalaRequest datos) {
        var entity = new Sala(
                datos.codigo(),
                datos.nombre(),
                datos.ubicacion(),
                datos.capacidad(),
                Objects.requireNonNullElse(datos.habilitada(), true)
        );
        repository.crear(entity);
        return new SalaResponse(entity);
    }

    @Transactional(readOnly = true)
    public SalaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new SalaResponse(entity);
    }

    public SalaResponse actualizar(UUID id, SalaRequest datos, Set<UUID> reservasAceptadas) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        boolean habilitada = Objects.requireNonNullElse(datos.habilitada(), true);
        if (entity.getHabilitada() && !habilitada) {
            calendario.advertirDeshabilitacion(id, reservasAceptadas);
        }
        entity.actualizar(
                datos.codigo(),
                datos.nombre(),
                datos.ubicacion(),
                datos.capacidad(),
                habilitada
        );
        return new SalaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
