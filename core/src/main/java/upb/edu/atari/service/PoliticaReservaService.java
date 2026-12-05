package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.PoliticaReservaRequest;
import upb.edu.atari.repository.dto.PoliticaReservaResponse;
import upb.edu.atari.repository.entity.PoliticaReserva;
import upb.edu.atari.repository.repos.PoliticaReservaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.UUID;

@Service
@Transactional
public class PoliticaReservaService {
    private final PoliticaReservaRepository repository;

    public PoliticaReservaService(PoliticaReservaRepository repository) {
        this.repository = repository;
    }

    public PoliticaReservaResponse crear(PoliticaReservaRequest datos) {
        var entity = new PoliticaReserva(
                datos.vigenteDesde(),
                datos.duracionMaxMin(),
                datos.anticipacionMinimaMin(),
                datos.anticipacionMaximaMin(),
                datos.maxReservasSimultaneas(),
                datos.maxReservasPorPeriodo(),
                datos.periodo(),
                datos.plazoCancelacionMin(),
                datos.plazoModificacionMin(),
                datos.publicadoPor()
        );
        repository.crear(entity);
        return new PoliticaReservaResponse(entity);
    }

    @Transactional(readOnly = true)
    public PoliticaReservaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new PoliticaReservaResponse(entity);
    }

    public PoliticaReservaResponse actualizar(UUID id, PoliticaReservaRequest datos) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        entity.actualizar(
                datos.vigenteDesde(),
                datos.duracionMaxMin(),
                datos.anticipacionMinimaMin(),
                datos.anticipacionMaximaMin(),
                datos.maxReservasSimultaneas(),
                datos.maxReservasPorPeriodo(),
                datos.periodo(),
                datos.plazoCancelacionMin(),
                datos.plazoModificacionMin(),
                datos.publicadoPor()
        );
        return new PoliticaReservaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        repository.eliminar(entity);
    }
}
