package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import upb.edu.atari.repository.dto.SuspensionEstudianteResponse;
import upb.edu.atari.repository.entity.SuspensionEstudiante;
import upb.edu.atari.repository.repos.PerfilEstudianteRepository;
import upb.edu.atari.repository.repos.SuspensionEstudianteRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.FechaNoPermitidaException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class SuspensionEstudianteService {
    private final SuspensionEstudianteRepository repository;
    private final PerfilEstudianteRepository perfiles;
    private final Clock reloj;

    public SuspensionEstudianteService(SuspensionEstudianteRepository repository, PerfilEstudianteRepository perfiles, Clock reloj) {
        this.repository = repository;
        this.perfiles = perfiles;
        this.reloj = reloj;
    }

    public SuspensionEstudianteResponse aplicar(UUID estudianteId, UUID gestorId, String motivo, Instant fin) {
        bloquearPerfil(estudianteId);
        var ahora = reloj.instant();
        if (!fin.isAfter(ahora)) throw new FechaNoPermitidaException("El fin de la suspensión debe ser posterior a la hora actual.");
        if (repository.vigenteHasta(estudianteId, ahora).isPresent()) {
            throw new ConflictoCatalogoException("SUSPENSION_VIGENTE", "El estudiante ya tiene una suspensión vigente.");
        }
        var entity = new SuspensionEstudiante(estudianteId, gestorId, motivo.strip(), ahora, fin);
        repository.crear(entity);
        return new SuspensionEstudianteResponse(entity);
    }

    @Transactional(readOnly = true)
    public SuspensionEstudianteResponse obtener(UUID id) {
        var entity = repository.buscar(id, LockModeType.NONE)
                .orElseThrow(RecursoNoEncontradoException::new);
        return new SuspensionEstudianteResponse(entity);
    }

    public SuspensionEstudianteResponse levantar(UUID id, UUID gestorId, String motivo) {
        var entity = repository.buscar(id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(RecursoNoEncontradoException::new);
        bloquearPerfil(entity.getEstudianteId());
        var ahora = reloj.instant();
        if (entity.getLevantadaEn() != null || ahora.isBefore(entity.getInicio()) || !ahora.isBefore(entity.getFin())) {
            throw new ConflictoCatalogoException("SUSPENSION_NO_VIGENTE", "Solo se puede levantar una suspensión vigente.");
        }
        entity.levantar(gestorId, motivo.strip(), ahora);
        return new SuspensionEstudianteResponse(entity);
    }

    private void bloquearPerfil(UUID id) {
        perfiles.buscar(id, LockModeType.PESSIMISTIC_WRITE).orElseThrow(RecursoNoEncontradoException::new);
    }
}
