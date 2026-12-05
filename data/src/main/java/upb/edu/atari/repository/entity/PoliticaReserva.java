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

import upb.edu.atari.repository.enums.PeriodoCupo;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "politicas_reserva")
public class PoliticaReserva {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "vigente_desde")
    private Instant vigenteDesde;

    @Column(name = "duracion_max_min")
    private Integer duracionMaxMin;

    @Column(name = "anticipacion_minima_min")
    private Integer anticipacionMinimaMin;

    @Column(name = "anticipacion_maxima_min")
    private Integer anticipacionMaximaMin;

    @Column(name = "max_reservas_simultaneas")
    private Integer maxReservasSimultaneas;

    @Column(name = "max_reservas_por_periodo")
    private Integer maxReservasPorPeriodo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "periodo_cupo")
    private PeriodoCupo periodo;

    @Column(name = "plazo_cancelacion_min")
    private Integer plazoCancelacionMin;

    @Column(name = "plazo_modificacion_min")
    private Integer plazoModificacionMin;

    @Column(name = "publicado_por")
    private UUID publicadoPor;

    @CreationTimestamp
    @Column(name = "publicado_en", updatable = false)
    private Instant publicadoEn;

    protected PoliticaReserva() {
    }

    public PoliticaReserva(
            Instant vigenteDesde,
            Integer duracionMaxMin,
            Integer anticipacionMinimaMin,
            Integer anticipacionMaximaMin,
            Integer maxReservasSimultaneas,
            Integer maxReservasPorPeriodo,
            PeriodoCupo periodo,
            Integer plazoCancelacionMin,
            Integer plazoModificacionMin,
            UUID publicadoPor
    ) {
        actualizar(
                vigenteDesde,
                duracionMaxMin,
                anticipacionMinimaMin,
                anticipacionMaximaMin,
                maxReservasSimultaneas,
                maxReservasPorPeriodo,
                periodo,
                plazoCancelacionMin,
                plazoModificacionMin,
                publicadoPor
        );
    }

    public void actualizar(
            Instant vigenteDesde,
            Integer duracionMaxMin,
            Integer anticipacionMinimaMin,
            Integer anticipacionMaximaMin,
            Integer maxReservasSimultaneas,
            Integer maxReservasPorPeriodo,
            PeriodoCupo periodo,
            Integer plazoCancelacionMin,
            Integer plazoModificacionMin,
            UUID publicadoPor
    ) {
        this.vigenteDesde = vigenteDesde;
        this.duracionMaxMin = duracionMaxMin;
        this.anticipacionMinimaMin = anticipacionMinimaMin;
        this.anticipacionMaximaMin = anticipacionMaximaMin;
        this.maxReservasSimultaneas = maxReservasSimultaneas;
        this.maxReservasPorPeriodo = maxReservasPorPeriodo;
        this.periodo = periodo;
        this.plazoCancelacionMin = plazoCancelacionMin;
        this.plazoModificacionMin = plazoModificacionMin;
        this.publicadoPor = publicadoPor;
    }

    public UUID getId() {
        return id;
    }

    public Instant getVigenteDesde() {
        return vigenteDesde;
    }

    public Integer getDuracionMaxMin() {
        return duracionMaxMin;
    }

    public Integer getAnticipacionMinimaMin() {
        return anticipacionMinimaMin;
    }

    public Integer getAnticipacionMaximaMin() {
        return anticipacionMaximaMin;
    }

    public Integer getMaxReservasSimultaneas() {
        return maxReservasSimultaneas;
    }

    public Integer getMaxReservasPorPeriodo() {
        return maxReservasPorPeriodo;
    }

    public PeriodoCupo getPeriodo() {
        return periodo;
    }

    public Integer getPlazoCancelacionMin() {
        return plazoCancelacionMin;
    }

    public Integer getPlazoModificacionMin() {
        return plazoModificacionMin;
    }

    public UUID getPublicadoPor() {
        return publicadoPor;
    }

    public Instant getPublicadoEn() {
        return publicadoEn;
    }
}
