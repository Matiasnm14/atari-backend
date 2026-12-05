package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.ReservaRequest;
import upb.edu.atari.repository.dto.ReservaResponse;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class ReservaService {
    private final ReservaRepository repository;

    public ReservaService(ReservaRepository repository) {
        this.repository = repository;
    }

    public ReservaResponse crear(ReservaRequest datos) {
        var entity = new Reserva(
                datos.estudianteId(),
                datos.salaId(),
                datos.politicaReservaId(),
                datos.inicio(),
                datos.fin(),
                Objects.requireNonNullElse(datos.estado(), EstadoReserva.confirmada),
                datos.canceladaEn()
        );
        repository.crear(entity);
        return new ReservaResponse(entity);
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new ReservaResponse(entity);
    }

    public ReservaResponse actualizar(UUID id, ReservaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.estudianteId(),
                datos.salaId(),
                datos.politicaReservaId(),
                datos.inicio(),
                datos.fin(),
                Objects.requireNonNullElse(datos.estado(), EstadoReserva.confirmada),
                datos.canceladaEn()
        );
        return new ReservaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
