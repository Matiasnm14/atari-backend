package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.HorarioSala;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
                from HorarioSala horario where horario.salaId = :salaId
                order by horario.diaSemana nulls last, horario.fechaInicio, horario.fechaFin, horario.abre
                """, HorarioSala.class)
                .setParameter("salaId", salaId)
                .getResultList();
    }

    public Set<UUID> salasConHorario(Set<UUID> salaIds, Short diaSemana, LocalDate fechaInicio, LocalDate fechaFin,
                                    LocalTime abre, LocalTime cierra) {
        var ids = entityManager.createQuery("""
                select horario.salaId from HorarioSala horario
                where horario.salaId in :salaIds and horario.diaSemana is not distinct from :diaSemana
                    and horario.fechaInicio is not distinct from :fechaInicio
                    and horario.fechaFin is not distinct from :fechaFin
                    and horario.abre = :abre and horario.cierra = :cierra
                """, UUID.class)
                .setParameter("salaIds", salaIds)
                .setParameter("diaSemana", diaSemana)
                .setParameter("fechaInicio", fechaInicio)
                .setParameter("fechaFin", fechaFin)
                .setParameter("abre", abre)
                .setParameter("cierra", cierra)
                .getResultList();
        return Set.copyOf(ids);
    }

    public void eliminar(HorarioSala entity) {
        entityManager.remove(entity);
    }
}
