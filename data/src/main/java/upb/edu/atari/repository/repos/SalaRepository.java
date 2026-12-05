package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.Sala;

import java.util.Optional;
import java.util.UUID;

@Repository
public class SalaRepository {
    private final EntityManager entityManager;

    public SalaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(Sala entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<Sala> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(Sala.class, id, lockMode));
    }

    public void eliminar(Sala entity) {
        entityManager.remove(entity);
    }
}
