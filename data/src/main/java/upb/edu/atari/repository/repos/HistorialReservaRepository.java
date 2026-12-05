package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.HistorialReserva;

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

    public void eliminar(HistorialReserva entity) {
        entityManager.remove(entity);
    }
}
