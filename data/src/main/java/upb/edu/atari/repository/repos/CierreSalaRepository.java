package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.CierreSala;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public class CierreSalaRepository {
    private final EntityManager entityManager;

    public CierreSalaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(CierreSala entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<CierreSala> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(CierreSala.class, id, lockMode));
    }

    public Optional<UUID> buscarSalaId(UUID id) {
        return Optional.ofNullable(entityManager.createQuery(
                "select cierre.salaId from CierreSala cierre where cierre.id = :id", UUID.class)
                .setParameter("id", id)
                .getSingleResultOrNull());
    }

    public List<CierreSala> listarPorSala(UUID salaId) {
        return entityManager.createQuery("""
                from CierreSala cierre where cierre.salaId = :salaId order by cierre.inicio
                """, CierreSala.class)
                .setParameter("salaId", salaId)
                .getResultList();
    }

    public List<CierreSala> buscarSolapados(UUID salaId, Instant inicio, Instant fin) {
        return entityManager.createQuery("""
                from CierreSala cierre
                where cierre.salaId = :salaId and cierre.fin > :inicio and cierre.inicio < :fin
                """, CierreSala.class)
                .setParameter("salaId", salaId)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .getResultList();
    }

    public Set<UUID> salasConCierre(Set<UUID> salaIds, Instant inicio, Instant fin, String motivo) {
        var ids = entityManager.createQuery("""
                select distinct cierre.salaId from CierreSala cierre
                where cierre.salaId in :salaIds and cierre.inicio = :inicio and cierre.fin = :fin
                    and cierre.motivo = :motivo
                """, UUID.class)
                .setParameter("salaIds", salaIds)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .setParameter("motivo", motivo)
                .getResultList();
        return Set.copyOf(ids);
    }

    public void eliminar(CierreSala entity) {
        entityManager.remove(entity);
    }
}
