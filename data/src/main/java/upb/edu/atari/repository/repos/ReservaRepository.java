package upb.edu.atari.repository.repos;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import upb.edu.atari.repository.dto.ConstanciaReservaResponse;
import upb.edu.atari.repository.dto.ReservaGestionResponse;
import upb.edu.atari.repository.dto.ReservasPorSalaResponse;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservaRepository {
    private static final String CONSULTA_CONSTANCIAS_PROPIAS = """
            select new upb.edu.atari.repository.dto.ConstanciaReservaResponse(
                reserva.id, reserva.codigoConstancia, reserva.salaId, sala.nombre,
                reserva.inicio, reserva.fin, reserva.estado, politica.plazoCancelacionMin, politica.plazoModificacionMin)
            from Reserva reserva join Sala sala on sala.id = reserva.salaId
            join PoliticaReserva politica on politica.id = reserva.politicaReservaId
            where reserva.estudianteId = :estudianteId
            """;

    private static final String CONSULTA_GESTION = """
            select new upb.edu.atari.repository.dto.ReservaGestionResponse(
                reserva.id, reserva.codigoConstancia, reserva.estudianteId, estudiante.codigoUniversitario,
                reserva.salaId, sala.nombre, reserva.politicaReservaId, reserva.inicio, reserva.fin, reserva.estado,
                reserva.confirmadaEn, reserva.canceladaEn)
            from Reserva reserva join Sala sala on sala.id = reserva.salaId
            join UsuarioUniversitario estudiante on estudiante.id = reserva.estudianteId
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

    public Optional<UUID> buscarEstudianteId(UUID id) {
        return Optional.ofNullable(entityManager.createQuery("select estudianteId from Reserva where id = :id", UUID.class)
                .setParameter("id", id).getSingleResultOrNull());
    }

    public Optional<UUID> buscarConfirmadaEn(UUID salaId, Instant hora) {
        return Optional.ofNullable(entityManager.createQuery("""
                select reserva.id from Reserva reserva
                where reserva.salaId = :salaId and reserva.estado = :estado
                    and reserva.inicio <= :hora and reserva.fin > :hora
                """, UUID.class)
                .setParameter("salaId", salaId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("hora", hora).getSingleResultOrNull());
    }

    public Optional<ReservaGestionResponse> buscarGestion(UUID id) {
        return Optional.ofNullable(entityManager.createQuery(CONSULTA_GESTION + "where reserva.id = :id", ReservaGestionResponse.class)
                .setParameter("id", id).getSingleResultOrNull());
    }

    public List<ReservaGestionResponse> listarGestion(UUID salaId, Instant desde, Instant hasta, EstadoReserva estado) {
        var filtros = new ArrayList<String>();
        var parametros = new HashMap<String, Object>();
        if (salaId != null) {
            filtros.add("reserva.salaId = :salaId");
            parametros.put("salaId", salaId);
        }
        if (desde != null && hasta != null) {
            filtros.add("reserva.inicio >= :desde and reserva.inicio < :hasta");
            parametros.put("desde", desde);
            parametros.put("hasta", hasta);
        }
        if (estado != null) {
            filtros.add("reserva.estado = :estado");
            parametros.put("estado", estado);
        }
        var condiciones = filtros.isEmpty() ? "" : "where " + String.join(" and ", filtros);
        var consulta = entityManager.createQuery(CONSULTA_GESTION + condiciones + " order by reserva.inicio desc, reserva.id",
                ReservaGestionResponse.class);
        parametros.forEach(consulta::setParameter);
        return consulta.getResultList();
    }

    public List<ConstanciaReservaResponse> listarPropias(UUID estudianteId) {
        return entityManager.createQuery(CONSULTA_CONSTANCIAS_PROPIAS + "order by reserva.inicio desc, reserva.id",
                        ConstanciaReservaResponse.class)
                .setParameter("estudianteId", estudianteId)
                .getResultList();
    }

    public List<ReservasPorSalaResponse> contarPorSala(Instant desde, Instant hasta, UUID salaId) {
        var filtroSala = salaId == null ? "" : " and reserva.salaId = :salaId";
        var consulta = entityManager.createQuery("""
                select new upb.edu.atari.repository.dto.ReservasPorSalaResponse(sala.id, sala.nombre,
                    sum(case when reserva.estado = :confirmada then 1 else 0 end),
                    sum(case when reserva.estado = :cancelada then 1 else 0 end), count(reserva))
                from Reserva reserva join Sala sala on sala.id = reserva.salaId
                where reserva.inicio >= :desde and reserva.inicio < :hasta
                """ + filtroSala + " group by sala.id, sala.nombre order by sala.nombre, sala.id", ReservasPorSalaResponse.class)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .setParameter("confirmada", EstadoReserva.confirmada)
                .setParameter("cancelada", EstadoReserva.cancelada);
        if (salaId != null) {
            consulta.setParameter("salaId", salaId);
        }
        return consulta.getResultList();
    }

    public Optional<Reserva> bloquearPropia(UUID estudianteId, UUID reservaId) {
        return Optional.ofNullable(entityManager.createQuery("""
                from Reserva reserva where reserva.id = :reservaId and reserva.estudianteId = :estudianteId
                """, Reserva.class)
                .setParameter("reservaId", reservaId)
                .setParameter("estudianteId", estudianteId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getSingleResultOrNull());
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
        return buscarConfirmadasSolapadas(salaId, inicio, fin, null);
    }

    public List<Reserva> buscarConfirmadasSolapadas(UUID salaId, Instant inicio, Instant fin, UUID reservaExcluida) {
        return entityManager.createQuery("""
                from Reserva reserva
                where reserva.salaId = :salaId and reserva.estado = :estado
                    and reserva.fin > :inicio and reserva.inicio < :fin
                    and reserva.id is distinct from :reservaExcluida
                order by reserva.inicio, reserva.id
                """, Reserva.class)
                .setParameter("salaId", salaId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .setParameter("reservaExcluida", reservaExcluida)
                .getResultList();
    }

    public long contarConfirmadasPendientes(UUID estudianteId, Instant ahora, UUID reservaExcluida) {
        return entityManager.createQuery("""
                select count(reserva) from Reserva reserva
                where reserva.estudianteId = :estudianteId and reserva.estado = :estado and reserva.fin > :ahora
                    and reserva.id is distinct from :reservaExcluida
                """, Long.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("ahora", ahora)
                .setParameter("reservaExcluida", reservaExcluida)
                .getSingleResult();
    }

    public long contarConfirmadasEnPeriodo(UUID estudianteId, Instant inicio, Instant fin, UUID reservaExcluida) {
        return entityManager.createQuery("""
                select count(reserva) from Reserva reserva
                where reserva.estudianteId = :estudianteId and reserva.estado = :estado
                    and reserva.inicio >= :inicio and reserva.inicio < :fin
                    and reserva.id is distinct from :reservaExcluida
                """, Long.class)
                .setParameter("estudianteId", estudianteId)
                .setParameter("estado", EstadoReserva.confirmada)
                .setParameter("inicio", inicio)
                .setParameter("fin", fin)
                .setParameter("reservaExcluida", reservaExcluida)
                .getSingleResult();
    }
}
