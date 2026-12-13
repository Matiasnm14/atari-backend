package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import upb.edu.atari.repository.dto.IdentidadResponse;
import upb.edu.atari.repository.entity.PerfilEstudiante;
import upb.edu.atari.repository.entity.UsuarioUniversitario;
import upb.edu.atari.repository.enums.EstadoHabilitacion;
import upb.edu.atari.repository.repos.PerfilEstudianteRepository;
import upb.edu.atari.repository.repos.SuspensionEstudianteRepository;
import upb.edu.atari.repository.repos.UsuarioUniversitarioRepository;
import upb.edu.atari.service.exception.EstudianteNoHabilitadoException;
import upb.edu.atari.service.exception.EstudianteSuspendidoException;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

@Service
public class IdentidadService {
    private final UsuarioUniversitarioRepository usuarios;
    private final PerfilEstudianteRepository perfiles;
    private final SuspensionEstudianteRepository suspensiones;
    private final Clock reloj;

    public IdentidadService(UsuarioUniversitarioRepository usuarios, PerfilEstudianteRepository perfiles,
                            SuspensionEstudianteRepository suspensiones, Clock reloj) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.suspensiones = suspensiones;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public Optional<IdentidadResponse> obtenerActiva(UUID usuarioId) {
        return buscarActiva(usuarioId, LockModeType.NONE)
                .map(usuario -> {
                    var habilitacion = habilitacion(usuarioId, LockModeType.NONE);
                    var ahora = reloj.instant();
                    var fin = habilitacion == null ? null : suspensiones.vigenteHasta(usuarioId, ahora).orElse(null);
                    var inicio = habilitacion == null || fin != null ? null : suspensiones.proximoInicio(usuarioId, ahora).orElse(null);
                    return new IdentidadResponse(
                            usuarioId, usuario.getCodigoUniversitario(), usuario.getNombreCompleto(),
                            usuario.getEsGestor(), habilitacion, puedeReservar(habilitacion) && fin == null, fin, inicio
                    );
                });
    }

    @Transactional(readOnly = true)
    public boolean esGestorActivo(UUID usuarioId) {
        return buscarActiva(usuarioId, LockModeType.NONE)
                .map(UsuarioUniversitario::getEsGestor)
                .orElse(false);
    }

    @Transactional
    public void exigirHabilitacion(UUID estudianteId) {
        // Las confirmaciones del mismo estudiante se turnan antes de consultar el cupo.
        if (!puedeReservar(bloquearPerfilActivo(estudianteId, LockModeType.PESSIMISTIC_WRITE))) {
            throw new EstudianteNoHabilitadoException();
        }
        if (suspensiones.vigenteHasta(estudianteId, reloj.instant()).isPresent()) throw new EstudianteSuspendidoException();
    }

    @Transactional
    public void exigirPerfilEstudianteActivo(UUID estudianteId) {
        bloquearPerfilActivo(estudianteId, LockModeType.PESSIMISTIC_READ);
    }

    private EstadoHabilitacion bloquearPerfilActivo(UUID estudianteId, LockModeType lockMode) {
        buscarActiva(estudianteId, LockModeType.PESSIMISTIC_READ)
                .orElseThrow(EstudianteNoHabilitadoException::new);
        return perfiles.buscar(estudianteId, lockMode).orElseThrow(EstudianteNoHabilitadoException::new)
                .getHabilitacion();
    }

    private Optional<UsuarioUniversitario> buscarActiva(UUID usuarioId, LockModeType lockMode) {
        return usuarios.buscar(usuarioId, lockMode).filter(UsuarioUniversitario::getActivo);
    }

    private EstadoHabilitacion habilitacion(UUID usuarioId, LockModeType lockMode) {
        return perfiles.buscar(usuarioId, lockMode).map(PerfilEstudiante::getHabilitacion).orElse(null);
    }

    private boolean puedeReservar(EstadoHabilitacion habilitacion) {
        return habilitacion == EstadoHabilitacion.habilitado;
    }
}
