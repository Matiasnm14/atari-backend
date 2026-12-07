package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.dto.ConstanciaReservaResponse;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservaRepository {
    private static final String CONSULTA_CONSTANCIAS_PROPIAS = """
            select new upb.edu.atari.repository.dto.ConstanciaReservaResponse(
                reserva.id, reserva.codigoConstancia, reserva.salaId, sala.nombre,
                reserva.inicio, reserva.fin, reserva.estado)
            from Reserva reserva join Sala sala on sala.id = reserva.salaId
            where reserva.estudianteId = :estudianteId
            """;

    private final EntityManager entityManager;

    public ReservaRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void crear(Reserva entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    public Optional<Reserva> buscar(UUID id, LockModeType lockMode) {
        return Optional.ofNullable(entityManager.find(Reserva.class, id, lockMode));
    }

    public List<ConstanciaReservaResponse> listarPropias(UUID estudianteId) {
        return entityManager.createQuery(CONSULTA_CONSTANCIAS_PROPIAS + "order by reserva.inicio desc, reserva.id",
                        ConstanciaReservaResponse.class)
                .setParameter("estudianteId", estudianteId)
                .getResultList();
    }

    public Optional<ConstanciaReservaResponse> buscarConstanciaPropia(UUID estudianteId, UUID reservaId) {
        return Optional.ofNullable(entityManager.createQuery(
                        CONSULTA_CONSTANCIAS_PROPIAS + "and reserva.id = :reservaId", ConstanciaReservaResponse.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("reservaId", reservaId)
                .getSingleResultOrNull());
    }

    public List<Reserva> buscarConfirmadasDesde(UUID salaId, Instant inicio) {
        return entityManager.createQuery("""
                from Reserva reserva
                where reserva.salaId = :salaId and reserva.estado = :estado and reserva.fin > :inicio
                order by reserva.inicio, reserva.id
                """, Reserva.class)
                .setParameter("salaId", salaId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .getResultList();
    }

    public List<Reserva> buscarConfirmadasSolapadas(UUID salaId, Instant inicio, Instant fin) {
        return entityManager.createQuery("""
                from Reserva reserva
                where reserva.salaId = :salaId and reserva.estado = :estado
                    and reserva.fin > :inicio and reserva.inicio < :fin
                order by reserva.inicio, reserva.id
                """, Reserva.class)
                .setParameter("salaId", salaId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .getResultList();
    }

    public long contarConfirmadasPendientes(UUID estudianteId, Instant ahora) {
        return entityManager.createQuery("""
                select count(reserva) from Reserva reserva
                where reserva.estudianteId = :estudianteId and reserva.estado = :estado and reserva.fin > :ahora
                """, Long.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("ahora", ahora)
                .getSingleResult();
    }

    public long contarConfirmadasEnPeriodo(UUID estudianteId, Instant inicio, Instant fin) {
        return entityManager.createQuery("""
                select count(reserva) from Reserva reserva
                where reserva.estudianteId = :estudianteId and reserva.estado = :estado
                    and reserva.inicio >= :inicio and reserva.inicio < :fin
                """, Long.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .getSingleResult();
    }

    public void eliminar(Reserva entity) {
        entityManager.remove(entity);
    }
}
