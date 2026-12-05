package upb.edu.atari.repository.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import upb.edu.atari.repository.entityid.SalaEquipamientoId;

@Entity
@Table(name = "salas_equipamientos")
public class SalaEquipamiento {
    @EmbeddedId
    private SalaEquipamientoId id;

    private int cantidad;

    protected SalaEquipamiento() {
    }

    public SalaEquipamiento(SalaEquipamientoId id, int cantidad) {
        this.id = id;
        actualizar(cantidad);
    }

    public void actualizar(int cantidad) {
        this.cantidad = cantidad;
    }

    public SalaEquipamientoId getId() {
        return id;
    }

    public int getCantidad() {
        return cantidad;
    }
}
