package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "incidencias_tecnicas")
public class IncidenciaTecnica {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "codigo_correlacion")
    private UUID codigoCorrelacion;

    @Column(name = "reserva_id")
    private UUID reservaId;

    private String operacion;

    @Column(name = "codigo_error")
    private String codigoError;

    @Column(name = "detalle_seguro")
    private String detalleSeguro;

    @CreationTimestamp
    @Column(name = "ocurrida_en", updatable = false)
    private Instant ocurridaEn;

    protected IncidenciaTecnica() {
    }

    public IncidenciaTecnica(
            UUID codigoCorrelacion,
            UUID reservaId,
            String operacion,
            String codigoError,
            String detalleSeguro
    ) {
        actualizar(codigoCorrelacion, reservaId, operacion, codigoError, detalleSeguro);
    }

    public void actualizar(
            UUID codigoCorrelacion,
            UUID reservaId,
            String operacion,
            String codigoError,
            String detalleSeguro
    ) {
        this.codigoCorrelacion = codigoCorrelacion;
        this.reservaId = reservaId;
        this.operacion = operacion;
        this.codigoError = codigoError;
        this.detalleSeguro = detalleSeguro;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCodigoCorrelacion() {
        return codigoCorrelacion;
    }

    public UUID getReservaId() {
        return reservaId;
    }

    public String getOperacion() {
        return operacion;
    }

    public String getCodigoError() {
        return codigoError;
    }

    public String getDetalleSeguro() {
        return detalleSeguro;
    }

    public Instant getOcurridaEn() {
        return ocurridaEn;
    }
}
