package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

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
    private short diaSemana;

    private LocalTime abre;

    private LocalTime cierra;

    protected HorarioSala() {
    }

    public HorarioSala(UUID salaId, short diaSemana, LocalTime abre, LocalTime cierra) {
        actualizar(salaId, diaSemana, abre, cierra);
    }

    public void actualizar(UUID salaId, short diaSemana, LocalTime abre, LocalTime cierra) {
        this.salaId = salaId;
        this.diaSemana = diaSemana;
        this.abre = abre;
        this.cierra = cierra;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSalaId() {
        return salaId;
    }

    public short getDiaSemana() {
        return diaSemana;
    }

    public LocalTime getAbre() {
        return abre;
    }

    public LocalTime getCierra() {
        return cierra;
    }
}
