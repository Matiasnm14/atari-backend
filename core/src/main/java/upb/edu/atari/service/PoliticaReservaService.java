package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.PoliticaReservaRequest;
import upb.edu.atari.repository.dto.PoliticaReservaResponse;
import upb.edu.atari.repository.dto.PoliticasGestionResponse;
import upb.edu.atari.repository.entity.PoliticaReserva;
import upb.edu.atari.repository.repos.PoliticaReservaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.LimiteReservaException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class PoliticaReservaService {
    private final PoliticaReservaRepository repository;
    private final Clock reloj;

    public PoliticaReservaService(PoliticaReservaRepository repository, Clock reloj) {
        this.repository = repository;
        this.reloj = reloj;
    }

    public PoliticaReservaResponse crear(UUID gestorId, PoliticaReservaRequest datos) {
        var ahora = reloj.instant();
        var entity = new PoliticaReserva(
                validar(datos, ahora),
                datos.duracionMaxMin(),
                datos.anticipacionMinimaMin(),
                datos.anticipacionMaximaMin(),
                datos.maxReservasSimultaneas(),
                datos.maxReservasPorPeriodo(),
                datos.periodo(),
                datos.plazoCancelacionMin(),
                datos.plazoModificacionMin(),
                gestorId,
                ahora
        );
        repository.crear(entity);
        return new PoliticaReservaResponse(entity);
    }

    @Transactional(readOnly = true)
    public PoliticasGestionResponse listar() {
        var ahora = reloj.instant();
        var versiones = repository.listar().stream().map(PoliticaReservaResponse::new).toList();
        var vigente = versiones.stream().filter(version -> !version.vigenteDesde().isAfter(ahora))
                .findFirst().map(PoliticaReservaResponse::id).orElse(null);
        return new PoliticasGestionResponse(ahora, vigente, versiones);
    }

    @Transactional(readOnly = true)
    public Integer duracionMaximaVigente(Instant ahora) {
        return repository.buscarVigente(ahora, LockModeType.NONE).map(PoliticaReserva::getDuracionMaxMin).orElse(null);
    }

    @Transactional(readOnly = true)
    public PoliticaReservaResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new PoliticaReservaResponse(entity);
    }

    public PoliticaReservaResponse actualizar(UUID id, PoliticaReservaRequest datos) {
        var entity = obtenerParaCambio(id);
        var ahora = reloj.instant();
        exigirProgramadaSinReservas(entity, ahora);
        entity.actualizar(
                validar(datos, ahora),
                datos.duracionMaxMin(),
                datos.anticipacionMinimaMin(),
                datos.anticipacionMaximaMin(),
                datos.maxReservasSimultaneas(),
                datos.maxReservasPorPeriodo(),
                datos.periodo(),
                datos.plazoCancelacionMin(),
                datos.plazoModificacionMin()
        );
        return new PoliticaReservaResponse(entity);
    }

    public void eliminar(UUID id) {
        var entity = obtenerParaCambio(id);
        exigirProgramadaSinReservas(entity, reloj.instant());
        repository.eliminar(entity);
    }

    private PoliticaReserva obtenerParaCambio(UUID id) {
        return repository.buscar(id, LockModeType.PESSIMISTIC_WRITE).orElseThrow(RecursoNoEncontradoException::new);
    }

    private void exigirProgramadaSinReservas(PoliticaReserva politica, Instant ahora) {
        if (!politica.getVigenteDesde().isAfter(ahora) || repository.tieneReservas(politica.getId())) {
            throw new ConflictoCatalogoException("POLITICA_PROTEGIDA",
                    "Esta versión ya entró en vigor o tiene reservas asociadas. Publica una nueva versión para cambiar los límites.");
        }
    }

    private Instant validar(PoliticaReservaRequest datos, Instant ahora) {
        var desde = datos.vigenteDesde();
        var inmediata = Boolean.TRUE.equals(datos.activarAhora());
        if ((inmediata && desde != null) || (!inmediata && desde == null)) {
            throw new LimiteReservaException("POLITICA_INVALIDA", "Elige una fecha de inicio o activa la política ahora.");
        }
        if (desde != null && desde.isBefore(ahora)) {
            throw new LimiteReservaException("POLITICA_INVALIDA", "La vigencia de una política comienza ahora o en el futuro.");
        }
        var minima = datos.anticipacionMinimaMin();
        var maxima = datos.anticipacionMaximaMin();
        if (minima != null && maxima != null && minima > maxima) {
            throw new LimiteReservaException("POLITICA_INVALIDA",
                    "La anticipación máxima debe ser igual o mayor que la mínima.");
        }
        if ((datos.maxReservasPorPeriodo() == null) != (datos.periodo() == null)) {
            throw new LimiteReservaException("POLITICA_INVALIDA", "Indica juntos el cupo de reservas y su período.");
        }
        return inmediata ? ahora : desde;
    }
}
