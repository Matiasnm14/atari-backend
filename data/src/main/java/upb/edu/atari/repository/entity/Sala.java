package upb.edu.atari.repository.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "salas")
public class Sala {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    private String codigo;

    private String nombre;

    private String ubicacion;

    private int capacidad;

    private boolean habilitada;

    protected Sala() {
    }

    public Sala(String codigo, String nombre, String ubicacion, int capacidad, boolean habilitada) {
        actualizar(codigo, nombre, ubicacion, capacidad, habilitada);
    }

    public void actualizar(String codigo, String nombre, String ubicacion, int capacidad, boolean habilitada) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.ubicacion = ubicacion;
        this.capacidad = capacidad;
        this.habilitada = habilitada;
    }

    public UUID getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public boolean getHabilitada() {
        return habilitada;
    }
}
