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
@Table(name = "cierres_sala")
public class CierreSala {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "sala_id")
    private UUID salaId;

    private Instant inicio;

    private Instant fin;

    private String motivo;

    @Column(name = "registrado_por")
    private UUID registradoPor;

    @CreationTimestamp
    @Column(name = "registrado_en", updatable = false)
    private Instant registradoEn;

    protected CierreSala() {
    }

    public CierreSala(UUID salaId, Instant inicio, Instant fin, String motivo, UUID registradoPor) {
        actualizar(salaId, inicio, fin, motivo, registradoPor);
    }

    public void actualizar(UUID salaId, Instant inicio, Instant fin, String motivo, UUID registradoPor) {
        this.salaId = salaId;
        this.inicio = inicio;
        this.fin = fin;
        this.motivo = motivo;
        this.registradoPor = registradoPor;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSalaId() {
        return salaId;
    }

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFin() {
        return fin;
    }

    public String getMotivo() {
        return motivo;
    }

    public UUID getRegistradoPor() {
        return registradoPor;
    }

    public Instant getRegistradoEn() {
        return registradoEn;
    }
}
