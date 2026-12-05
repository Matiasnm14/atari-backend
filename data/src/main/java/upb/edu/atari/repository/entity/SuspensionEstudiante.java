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
@Table(name = "suspensiones_estudiante")
public class SuspensionEstudiante {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "estudiante_id")
    private UUID estudianteId;

    @Column(name = "aplicada_por")
    private UUID aplicadaPor;

    @CreationTimestamp
    @Column(name = "registrada_en", updatable = false)
    private Instant registradaEn;

    private String motivo;

    private Instant inicio;

    private Instant fin;

    @Column(name = "levantada_en")
    private Instant levantadaEn;

    @Column(name = "levantada_por")
    private UUID levantadaPor;

    @Column(name = "motivo_levantamiento")
    private String motivoLevantamiento;

    protected SuspensionEstudiante() {
    }

    public SuspensionEstudiante(
            UUID estudianteId,
            UUID aplicadaPor,
            String motivo,
            Instant inicio,
            Instant fin,
            Instant levantadaEn,
            UUID levantadaPor,
            String motivoLevantamiento
    ) {
        actualizar(estudianteId, aplicadaPor, motivo, inicio, fin, levantadaEn, levantadaPor, motivoLevantamiento);
    }

    public void actualizar(
            UUID estudianteId,
            UUID aplicadaPor,
            String motivo,
            Instant inicio,
            Instant fin,
            Instant levantadaEn,
            UUID levantadaPor,
            String motivoLevantamiento
    ) {
        this.estudianteId = estudianteId;
        this.aplicadaPor = aplicadaPor;
        this.motivo = motivo;
        this.inicio = inicio;
        this.fin = fin;
        this.levantadaEn = levantadaEn;
        this.levantadaPor = levantadaPor;
        this.motivoLevantamiento = motivoLevantamiento;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEstudianteId() {
        return estudianteId;
    }

    public UUID getAplicadaPor() {
        return aplicadaPor;
    }

    public Instant getRegistradaEn() {
        return registradaEn;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFin() {
        return fin;
    }

    public Instant getLevantadaEn() {
        return levantadaEn;
    }

    public UUID getLevantadaPor() {
        return levantadaPor;
    }

    public String getMotivoLevantamiento() {
        return motivoLevantamiento;
    }
}
