package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.IncidenciaTecnica;

import java.util.Optional;
import java.util.UUID;

@Repository
public class IncidenciaTecnicaRepository {
    private final EntityManager entityManager;

    public IncidenciaTecnicaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(IncidenciaTecnica entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<IncidenciaTecnica> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(IncidenciaTecnica.class, id, lockMode));
    }

    public void eliminar(IncidenciaTecnica entity) {
        entityManager.remove(entity);
    }
}
