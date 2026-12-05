package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.HorarioSala;

import java.util.Optional;
import java.util.UUID;

@Repository
public class HorarioSalaRepository {
    private final EntityManager entityManager;

    public HorarioSalaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(HorarioSala entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<HorarioSala> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(HorarioSala.class, id, lockMode));
    }

    public void eliminar(HorarioSala entity) {
        entityManager.remove(entity);
    }
}
