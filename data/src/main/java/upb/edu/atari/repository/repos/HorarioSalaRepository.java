package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.HorarioSala;

import java.util.List;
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

    public Optional<UUID> buscarSalaId(UUID id) {
        return Optional.ofNullable(entityManager.createQuery(
                "select horario.salaId from HorarioSala horario where horario.id = :id", UUID.class)
                .setParameter("id", id)
                .getSingleResultOrNull());
    }

    public List<HorarioSala> listarPorSala(UUID salaId) {
        return entityManager.createQuery("""
                from HorarioSala horario where horario.salaId = :salaId order by horario.diaSemana, horario.abre
                """, HorarioSala.class)
                .setParameter("salaId", salaId)
                .getResultList();
    }

    public void eliminar(HorarioSala entity) {
        entityManager.remove(entity);
    }
}
