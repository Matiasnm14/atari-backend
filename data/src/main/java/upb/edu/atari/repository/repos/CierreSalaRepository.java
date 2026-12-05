package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.CierreSala;

import java.util.Optional;
import java.util.UUID;

@Repository
public class CierreSalaRepository {
    private final EntityManager entityManager;

    public CierreSalaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(CierreSala entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<CierreSala> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(CierreSala.class, id, lockMode));
    }

    public void eliminar(CierreSala entity) {
        entityManager.remove(entity);
    }
}
