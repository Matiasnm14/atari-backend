package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.SalaEquipamiento;

import java.util.UUID;

public record SalaEquipamientoResponse(
        UUID salaId,
        UUID equipamientoId,
        int cantidad
) {
    public SalaEquipamientoResponse(SalaEquipamiento entity) {
        this(entity.getId().salaId(), entity.getId().equipamientoId(), entity.getCantidad());
    }
}
