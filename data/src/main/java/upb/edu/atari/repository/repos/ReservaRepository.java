package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.Reserva;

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

    public void eliminar(Reserva entity) {
        entityManager.remove(entity);
    }
}
