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

import upb.edu.atari.repository.enums.EstadoReserva;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservas")
public class Reserva {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "codigo_constancia", updatable = false)
    private UUID codigoConstancia;

    @Column(name = "estudiante_id")
    private UUID estudianteId;

    @Column(name = "sala_id")
    private UUID salaId;

    @Column(name = "politica_reserva_id")
    private UUID politicaReservaId;

    private Instant inicio;

    private Instant fin;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "estado_reserva")
    private EstadoReserva estado;

    @CreationTimestamp
    @Column(name = "confirmada_en", updatable = false)
    private Instant confirmadaEn;

    @Column(name = "cancelada_en")
    private Instant canceladaEn;

    protected Reserva() {
    }

    public Reserva(
            UUID estudianteId,
            UUID salaId,
            UUID politicaReservaId,
            Instant inicio,
            Instant fin,
            EstadoReserva estado,
            Instant canceladaEn
    ) {
        this.codigoConstancia = UUID.randomUUID();
        actualizar(estudianteId, salaId, politicaReservaId, inicio, fin, estado, canceladaEn);
    }

    public void actualizar(
            UUID estudianteId,
            UUID salaId,
            UUID politicaReservaId,
            Instant inicio,
            Instant fin,
            EstadoReserva estado,
            Instant canceladaEn
    ) {
        this.estudianteId = estudianteId;
        this.salaId = salaId;
        this.politicaReservaId = politicaReservaId;
        this.inicio = inicio;
        this.fin = fin;
        this.estado = estado;
        this.canceladaEn = canceladaEn;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCodigoConstancia() {
        return codigoConstancia;
    }

    public UUID getEstudianteId() {
        return estudianteId;
    }

    public UUID getSalaId() {
        return salaId;
    }

    public UUID getPoliticaReservaId() {
        return politicaReservaId;
    }

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFin() {
        return fin;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public Instant getConfirmadaEn() {
        return confirmadaEn;
    }

    public Instant getCanceladaEn() {
        return canceladaEn;
    }
}
