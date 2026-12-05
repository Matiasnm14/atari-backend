package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.SuspensionEstudiante;

import java.util.Optional;
import java.util.UUID;

@Repository
public class SuspensionEstudianteRepository {
    private final EntityManager entityManager;

    public SuspensionEstudianteRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(SuspensionEstudiante entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<SuspensionEstudiante> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(SuspensionEstudiante.class, id, lockMode));
    }

    public void eliminar(SuspensionEstudiante entity) {
        entityManager.remove(entity);
    }
}
