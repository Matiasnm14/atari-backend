package upb.edu.atari.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import upb.edu.atari.repository.dto.IncidenciaSalaResponse;
import upb.edu.atari.repository.dto.SuspensionEstudianteResponse;
import upb.edu.atari.repository.entity.IncidenciaSala;
import upb.edu.atari.repository.entity.IncidenciaSala.Estado;
import upb.edu.atari.repository.entity.IncidenciaSala.Tipo;
import upb.edu.atari.repository.repos.IncidenciaSalaRepository;
import upb.edu.atari.repository.repos.ReservaRepository;
import upb.edu.atari.service.exception.ConflictoCatalogoException;
import upb.edu.atari.service.exception.LimiteReservaException;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class IncidenciaSalaService {
    private final IncidenciaSalaRepository incidencias;
    private final ReservaRepository reservas;
    private final CalendarioSalaService calendario;
    private final IdentidadService identidad;
    private final SuspensionEstudianteService suspensiones;
    private final Clock reloj;

    public IncidenciaSalaService(IncidenciaSalaRepository incidencias, ReservaRepository reservas, CalendarioSalaService calendario,
                                 IdentidadService identidad, SuspensionEstudianteService suspensiones, Clock reloj) {
        this.incidencias = incidencias;
        this.reservas = reservas;
        this.calendario = calendario;
        this.identidad = identidad;
        this.suspensiones = suspensiones;
        this.reloj = reloj;
    }

    public UUID reportar(UUID estudianteId, UUID salaId, Tipo tipo, String detalle) {
        identidad.exigirPerfilEstudianteActivo(estudianteId);
        calendario.bloquearSalas(salaId);
        var ahora = reloj.instant();
        var reservaId = reservas.buscarConfirmadaEn(salaId, ahora).orElse(null);
        if (tipo == Tipo.desuso && reservaId == null) {
            throw new LimiteReservaException("SALA_SIN_RESERVA_VIGENTE", "Esta sala no tiene una reserva en curso para reportar desuso.");
        }
        var incidencia = new IncidenciaSala(salaId, reservaId, tipo, detalle == null ? null : detalle.strip(), ahora);
        incidencias.crear(incidencia);
        return incidencia.getId();
    }

    @Transactional(readOnly = true)
    public List<IncidenciaSalaResponse> listar(Estado estado) {
        return incidencias.listar(estado);
    }

    public void revisar(UUID id, UUID gestorId, boolean confirmar, String motivo) {
        var incidencia = incidencias.bloquear(id).orElseThrow(RecursoNoEncontradoException::new);
        if (incidencia.getEstado() != Estado.pendiente) {
            throw new ConflictoCatalogoException("INCIDENCIA_REVISADA", "La incidencia ya fue revisada.");
        }
        incidencia.revisar(confirmar ? Estado.confirmada : Estado.descartada, gestorId, motivo.strip(), reloj.instant());
    }

    public SuspensionEstudianteResponse suspender(UUID id, UUID gestorId, String motivo, Instant inicio, Instant fin) {
        var incidencia = incidencias.bloquear(id).orElseThrow(RecursoNoEncontradoException::new);
        if (incidencia.getEstado() != Estado.confirmada || incidencia.getReservaId() == null || incidencia.getSuspensionId() != null) {
            throw new ConflictoCatalogoException("INCIDENCIA_NO_SANCIONABLE",
                    "La incidencia debe estar confirmada, asociada a una reserva y sin una suspensión registrada.");
        }
        var titular = reservas.buscarEstudianteId(incidencia.getReservaId()).orElseThrow(RecursoNoEncontradoException::new);
        var suspension = suspensiones.aplicar(titular, gestorId, motivo, inicio, fin);
        incidencia.vincularSuspension(suspension.id());
        return suspension;
    }
}
