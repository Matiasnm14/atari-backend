package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "incidencias_sala")
public class IncidenciaSala {
    public enum Tipo { mal_uso, desuso }
    public enum Estado { pendiente, confirmada, descartada }

    @Id @GeneratedValue @UuidGenerator
    private UUID id;
    @Column(name = "sala_id")
    private UUID salaId;
    @Column(name = "reserva_id")
    private UUID reservaId;
    @Enumerated(EnumType.STRING)
    private Tipo tipo;
    private String detalle;
    @Column(name = "registrada_en")
    private Instant registradaEn;
    @Enumerated(EnumType.STRING)
    private Estado estado;
    @Column(name = "revisada_en")
    private Instant revisadaEn;
    @Column(name = "revisada_por")
    private UUID revisadaPor;
    @Column(name = "motivo_revision")
    private String motivoRevision;
    @Column(name = "suspension_id")
    private UUID suspensionId;

    protected IncidenciaSala() {
    }

    public IncidenciaSala(UUID salaId, UUID reservaId, Tipo tipo, String detalle, Instant ahora) {
        this.salaId = salaId;
        this.reservaId = reservaId;
        this.tipo = tipo;
        this.detalle = detalle;
        this.registradaEn = ahora;
        this.estado = Estado.pendiente;
    }

    public void revisar(Estado estado, UUID gestorId, String motivo, Instant ahora) {
        this.estado = estado;
        this.revisadaPor = gestorId;
        this.motivoRevision = motivo;
        this.revisadaEn = ahora;
    }

    public void vincularSuspension(UUID suspensionId) {
        this.suspensionId = suspensionId;
    }

    public UUID getId() { return id; }
    public UUID getReservaId() { return reservaId; }
    public Estado getEstado() { return estado; }
    public UUID getSuspensionId() { return suspensionId; }
}
