package upb.edu.atari.repository.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "equipamientos")
public class Equipamiento {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    private String nombre;

    protected Equipamiento() {
    }

    public Equipamiento(String nombre) {
        actualizar(nombre);
    }

    public void actualizar(String nombre) {
        this.nombre = nombre;
    }

    public UUID getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }
}
