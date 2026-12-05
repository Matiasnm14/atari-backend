package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.Sala;

import java.util.UUID;

public record SalaResponse(
        UUID id,
        String codigo,
        String nombre,
        String ubicacion,
        int capacidad,
        boolean habilitada
) {
    public SalaResponse(Sala entity) {
        this(
                entity.getId(),
                entity.getCodigo(),
                entity.getNombre(),
                entity.getUbicacion(),
                entity.getCapacidad(),
                entity.getHabilitada()
        );
    }
}
