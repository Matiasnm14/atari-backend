package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.Equipamiento;

import java.util.UUID;

public record EquipamientoResponse(
        UUID id,
        String nombre
) {
    public EquipamientoResponse(Equipamiento entity) {
        this(entity.getId(), entity.getNombre());
    }
}
