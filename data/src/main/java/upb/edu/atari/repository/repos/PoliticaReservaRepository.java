package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.PoliticaReserva;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PoliticaReservaRepository {
    private final EntityManager entityManager;

    public PoliticaReservaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(PoliticaReserva entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<PoliticaReserva> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(PoliticaReserva.class, id, lockMode));
    }

    public Optional<PoliticaReserva> buscarVigente(Instant ahora) {
        return Optional.ofNullable(entityManager.createQuery("""
                select politica from PoliticaReserva politica
                where politica.vigenteDesde <= :ahora
                order by politica.vigenteDesde desc
                """, PoliticaReserva.class)
                .setParameter("ahora", ahora)
                .setLockMode(LockModeType.PESSIMISTIC_READ)
                .setMaxResults(1)
                .getSingleResultOrNull());
    }

    public void eliminar(PoliticaReserva entity) {
        entityManager.remove(entity);
    }
}
