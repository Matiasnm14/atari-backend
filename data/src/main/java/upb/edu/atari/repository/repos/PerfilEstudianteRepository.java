package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.PerfilEstudiante;

import java.util.Optional;
import java.util.UUID;

@Repository
public class PerfilEstudianteRepository {
    private final EntityManager entityManager;

    public PerfilEstudianteRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(PerfilEstudiante entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<PerfilEstudiante> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(PerfilEstudiante.class, id, lockMode));
    }

    public void eliminar(PerfilEstudiante entity) {
        entityManager.remove(entity);
    }
}
