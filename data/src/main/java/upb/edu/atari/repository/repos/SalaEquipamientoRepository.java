package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.SalaEquipamiento;
import upb.edu.atari.repository.entityid.SalaEquipamientoId;

import java.util.Optional;

@Repository
public class SalaEquipamientoRepository {
    private final EntityManager entityManager;

    public SalaEquipamientoRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(SalaEquipamiento entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<SalaEquipamiento> buscar(SalaEquipamientoId id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(SalaEquipamiento.class, id, lockMode));
    }

    public void eliminar(SalaEquipamiento entity) {
        entityManager.remove(entity);
    }
}
