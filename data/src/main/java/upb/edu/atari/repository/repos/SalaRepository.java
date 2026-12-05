package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.Sala;

import java.util.List;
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

    public List<Sala> listar() {
        return entityManager.createQuery("from Sala sala order by sala.ubicacion, sala.codigo", Sala.class)
                .getResultList();
    }

    public List<Sala> listarHabilitadas() {
        return entityManager.createQuery("""
                from Sala sala where sala.habilitada = true order by sala.ubicacion, sala.codigo
                """, Sala.class).getResultList();
    }

    public void eliminar(Sala entity) {
        entityManager.remove(entity);
    }
}
