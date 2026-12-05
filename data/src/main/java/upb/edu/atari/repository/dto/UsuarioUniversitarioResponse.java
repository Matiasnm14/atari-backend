package upb.edu.atari.repository.dto;

import upb.edu.atari.repository.entity.UsuarioUniversitario;

import java.util.UUID;

public record UsuarioUniversitarioResponse(
        UUID id,
        String codigoUniversitario,
        String nombreCompleto,
        boolean esGestor,
        boolean activo
) {
    public UsuarioUniversitarioResponse(UsuarioUniversitario entity) {
        this(
                entity.getId(),
                entity.getCodigoUniversitario(),
                entity.getNombreCompleto(),
                entity.getEsGestor(),
                entity.getActivo()
        );
    }
}
