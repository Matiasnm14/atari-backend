package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.Sala;

import java.util.List;
import java.util.UUID;

public record FichaSalaResponse(
        UUID id,
        String codigo,
        String nombre,
        String ubicacion,
        int capacidad,
        boolean habilitada,
        List<EquipamientoFichaResponse> equipamiento
) {
    public FichaSalaResponse(Sala sala, List<EquipamientoFichaResponse> equipamiento) {
        this(sala.getId(), sala.getCodigo(), sala.getNombre(), sala.getUbicacion(),
                sala.getCapacidad(), sala.getHabilitada(), equipamiento);
    }
}
