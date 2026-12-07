package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.PoliticaReserva;

import java.time.Instant;
import java.util.List;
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

    public List<PoliticaReserva> listar() {
        return entityManager.createQuery("from PoliticaReserva politica order by politica.vigenteDesde desc",
                PoliticaReserva.class).getResultList();
    }

    public Optional<PoliticaReserva> buscarVigente(Instant ahora, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.createQuery("""
                select politica from PoliticaReserva politica
                where politica.vigenteDesde <= :ahora
                order by politica.vigenteDesde desc
                """, PoliticaReserva.class)
                .setParameter("ahora", ahora)
                .setLockMode(lockMode)
                .setMaxResults(1)
                .getSingleResultOrNull());
    }

    public boolean tieneReservas(UUID id) {
        return !entityManager.createQuery("select reserva.id from Reserva reserva where reserva.politicaReservaId = :id",
                        UUID.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultList().isEmpty();
    }

    public void eliminar(PoliticaReserva entity) {
        entityManager.remove(entity);
    }
}
