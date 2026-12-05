package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.Equipamiento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class EquipamientoRepository {
    private final EntityManager entityManager;

    public EquipamientoRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(Equipamiento entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<Equipamiento> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(Equipamiento.class, id, lockMode));
    }

    public List<Equipamiento> listar() {
        return entityManager.createQuery("from Equipamiento equipo order by equipo.nombre", Equipamiento.class)
                .getResultList();
    }

    public void eliminar(Equipamiento entity) {
        entityManager.remove(entity);
    }
}
