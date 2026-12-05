package upb.edu.atari.repository.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "usuarios_universitarios")
public class UsuarioUniversitario {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "codigo_universitario")
    private String codigoUniversitario;

    @Column(name = "nombre_completo")
    private String nombreCompleto;

    @Column(name = "es_gestor")
    private boolean esGestor;

    private boolean activo;

    protected UsuarioUniversitario() {
    }

    public UsuarioUniversitario(
            String codigoUniversitario,
            String nombreCompleto,
            boolean esGestor,
            boolean activo
    ) {
        actualizar(codigoUniversitario, nombreCompleto, esGestor, activo);
    }

    public void actualizar(String codigoUniversitario, String nombreCompleto, boolean esGestor, boolean activo) {
        this.codigoUniversitario = codigoUniversitario;
        this.nombreCompleto = nombreCompleto;
        this.esGestor = esGestor;
        this.activo = activo;
    }

    public UUID getId() {
        return id;
    }

    public String getCodigoUniversitario() {
        return codigoUniversitario;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public boolean getEsGestor() {
        return esGestor;
    }

    public boolean getActivo() {
        return activo;
    }
}
