package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import upb.edu.atari.repository.enums.AccionReserva;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "historial_reserva")
public class HistorialReserva {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "reserva_id")
    private UUID reservaId;

    @Column(name = "actor_id")
    private UUID actorId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "accion_reserva")
    private AccionReserva accion;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant fecha;

    private String motivo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode antes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode despues;

    protected HistorialReserva() {
    }

    public HistorialReserva(
            UUID reservaId,
            UUID actorId,
            AccionReserva accion,
            String motivo,
            JsonNode antes,
            JsonNode despues
    ) {
        actualizar(reservaId, actorId, accion, motivo, antes, despues);
    }

    public void actualizar(
            UUID reservaId,
            UUID actorId,
            AccionReserva accion,
            String motivo,
            JsonNode antes,
            JsonNode despues
    ) {
        this.reservaId = reservaId;
        this.actorId = actorId;
        this.accion = accion;
        this.motivo = motivo;
        this.antes = antes;
        this.despues = despues;
    }

    public UUID getId() {
        return id;
    }

    public UUID getReservaId() {
        return reservaId;
    }

    public UUID getActorId() {
        return actorId;
    }

    public AccionReserva getAccion() {
        return accion;
    }

    public Instant getFecha() {
        return fecha;
    }

    public String getMotivo() {
        return motivo;
    }

    public JsonNode getAntes() {
        return antes;
    }

    public JsonNode getDespues() {
        return despues;
    }
}
