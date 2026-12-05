package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservaRepository {
    private final EntityManager entityManager;

    public ReservaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(Reserva entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<Reserva> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(Reserva.class, id, lockMode));
    }

    public List<Reserva> buscarConfirmadasDesde(UUID salaId, Instant inicio) {
        return entityManager.createQuery("""
                from Reserva reserva
                where reserva.salaId = :salaId and reserva.estado = :estado and reserva.fin > :inicio
                order by reserva.inicio, reserva.id
                """, Reserva.class)
                .setParameter("salaId", salaId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .getResultList();
    }

    public List<Reserva> buscarConfirmadasSolapadas(UUID salaId, Instant inicio, Instant fin) {
        return entityManager.createQuery("""
                from Reserva reserva
                where reserva.salaId = :salaId and reserva.estado = :estado
                    and reserva.fin > :inicio and reserva.inicio < :fin
                order by reserva.inicio, reserva.id
                """, Reserva.class)
                .setParameter("salaId", salaId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .getResultList();
    }

    public void eliminar(Reserva entity) {
        entityManager.remove(entity);
    }
}
