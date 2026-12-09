package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.dto.HistorialReservaResponse;
import upb.edu.atari.repository.entity.HistorialReserva;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class HistorialReservaRepository {
    private final EntityManager entityManager;

    public HistorialReservaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(HistorialReserva entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<HistorialReserva> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(HistorialReserva.class, id, lockMode));
    }

    public List<HistorialReservaResponse> listarPorReserva(UUID reservaId) {
        return entityManager.createQuery("""
                select new upb.edu.atari.repository.dto.HistorialReservaResponse(
                    evento.id, evento.reservaId, evento.actorId, evento.accion, evento.fecha, evento.motivo,
                    evento.antes, evento.despues, actor.codigoUniversitario)
                from HistorialReserva evento join UsuarioUniversitario actor on actor.id = evento.actorId
                where evento.reservaId = :reservaId order by evento.fecha desc, evento.id desc
                """, HistorialReservaResponse.class)
                .setParameter("reservaId", reservaId).getResultList();
    }
}
