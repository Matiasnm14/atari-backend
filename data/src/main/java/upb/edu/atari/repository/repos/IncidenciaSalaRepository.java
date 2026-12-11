package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import upb.edu.atari.repository.dto.IncidenciaSalaResponse;
import upb.edu.atari.repository.entity.IncidenciaSala;
import upb.edu.atari.repository.entity.IncidenciaSala.Estado;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class IncidenciaSalaRepository {
    private final EntityManager entityManager;

    public IncidenciaSalaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(IncidenciaSala incidencia) {
        entityManager.persist(incidencia);
    }

    public Optional<IncidenciaSala> bloquear(UUID id) {
        return Optional.ofNullable(entityManager.find(IncidenciaSala.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    public List<IncidenciaSalaResponse> listar(Estado estado) {
        var filtro = estado == null ? "" : "where caso.estado = :estado ";
        var consulta = entityManager.createQuery("""
                select new upb.edu.atari.repository.dto.IncidenciaSalaResponse(
                    caso.id, sala.nombre, caso.reservaId, titular.codigoUniversitario, caso.tipo, caso.detalle,
                    caso.registradaEn, caso.estado, caso.revisadaEn, revisor.codigoUniversitario, caso.motivoRevision,
                    suspension.id, suspension.motivo, suspension.inicio, suspension.fin, gestor.codigoUniversitario,
                    suspension.levantadaEn, suspension.motivoLevantamiento, gestorLevantamiento.codigoUniversitario)
                from IncidenciaSala caso join Sala sala on sala.id = caso.salaId
                left join Reserva reserva on reserva.id = caso.reservaId
                left join UsuarioUniversitario titular on titular.id = reserva.estudianteId
                left join UsuarioUniversitario revisor on revisor.id = caso.revisadaPor
                left join SuspensionEstudiante suspension on suspension.id = caso.suspensionId
                left join UsuarioUniversitario gestor on gestor.id = suspension.aplicadaPor
                left join UsuarioUniversitario gestorLevantamiento on gestorLevantamiento.id = suspension.levantadaPor
                """ + filtro + "order by caso.registradaEn desc, caso.id", IncidenciaSalaResponse.class);
        if (estado != null) consulta.setParameter("estado", estado);
        return consulta.getResultList();
    }
}
