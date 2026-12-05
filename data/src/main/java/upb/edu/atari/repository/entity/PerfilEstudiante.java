package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import upb.edu.atari.repository.enums.EstadoHabilitacion;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "perfiles_estudiante")
public class PerfilEstudiante {
    @Id
    @Column(name = "usuario_id", updatable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "estado_habilitacion")
    private EstadoHabilitacion habilitacion;

    @Column(name = "verificado_en")
    private Instant verificadoEn;

    protected PerfilEstudiante() {
    }

    public PerfilEstudiante(UUID usuarioId, EstadoHabilitacion habilitacion, Instant verificadoEn) {
        this.usuarioId = usuarioId;
        actualizar(habilitacion, verificadoEn);
    }

    public void actualizar(EstadoHabilitacion habilitacion, Instant verificadoEn) {
        this.habilitacion = habilitacion;
        this.verificadoEn = verificadoEn;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public EstadoHabilitacion getHabilitacion() {
        return habilitacion;
    }

    public Instant getVerificadoEn() {
        return verificadoEn;
    }
}
