package upb.edu.atari.repository.entityid;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.UUID;

@Embeddable
public record SalaEquipamientoId(
        @Column(name = "sala_id") UUID salaId,
        @Column(name = "equipamiento_id") UUID equipamientoId
) {
}
