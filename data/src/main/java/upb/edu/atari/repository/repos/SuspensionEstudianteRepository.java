package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.entity.SuspensionEstudiante;

import java.time.Instant;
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

    public Optional<Instant> vigenteHasta(UUID estudianteId, Instant ahora) {
        return Optional.ofNullable(entityManager.createQuery("""
                select max(suspension.fin) from SuspensionEstudiante suspension
                where suspension.estudianteId = :estudianteId and suspension.levantadaEn is null
                    and suspension.inicio <= :ahora and suspension.fin > :ahora
                """, Instant.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("ahora", ahora).getSingleResult());
    }

    public Optional<Instant> proximoInicio(UUID estudianteId, Instant ahora) {
        return Optional.ofNullable(entityManager.createQuery("""
                select min(suspension.inicio) from SuspensionEstudiante suspension
                where suspension.estudianteId = :estudianteId and suspension.levantadaEn is null
                    and suspension.inicio > :ahora
                """, Instant.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("ahora", ahora).getSingleResult());
    }

    public boolean tieneSolapada(UUID estudianteId, Instant inicio, Instant fin) {
        return !entityManager.createQuery("""
                select suspension.id from SuspensionEstudiante suspension
                where suspension.estudianteId = :estudianteId and suspension.levantadaEn is null
                    and suspension.inicio < :fin and suspension.fin > :inicio
                """, UUID.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .setMaxResults(1).getResultList().isEmpty();
    }
}
