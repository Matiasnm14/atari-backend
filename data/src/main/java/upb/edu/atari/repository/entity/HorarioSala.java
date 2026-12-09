package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "horarios_sala")
public class HorarioSala {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "sala_id")
    private UUID salaId;

    @Column(name = "dia_semana")
    private Short diaSemana;

    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    private LocalTime abre;

    private LocalTime cierra;

    protected HorarioSala() {
    }

    public HorarioSala(UUID salaId, Short diaSemana, LocalDate fechaInicio, LocalDate fechaFin,
                       LocalTime abre, LocalTime cierra) {
        actualizar(salaId, diaSemana, fechaInicio, fechaFin, abre, cierra);
    }

    public void actualizar(UUID salaId, Short diaSemana, LocalDate fechaInicio, LocalDate fechaFin,
                           LocalTime abre, LocalTime cierra) {
        this.salaId = salaId;
        this.diaSemana = diaSemana;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.abre = abre;
        this.cierra = cierra;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSalaId() {
        return salaId;
    }

    public Short getDiaSemana() {
        return diaSemana;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public boolean aplicaEn(LocalDate fecha) {
        if (diaSemana != null) {
            return diaSemana == fecha.getDayOfWeek().getValue();
        }
        return !fecha.isBefore(fechaInicio) && !fecha.isAfter(fechaFin);
    }

    public LocalTime getAbre() {
        return abre;
    }

    public LocalTime getCierra() {
        return cierra;
    }
}
