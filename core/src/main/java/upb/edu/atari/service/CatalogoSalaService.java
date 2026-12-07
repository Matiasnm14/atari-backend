package upb.edu.atari.service;

import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import upb.edu.atari.repository.dto.FichaSalaResponse;
import upb.edu.atari.repository.dto.SalaResponse;
import upb.edu.atari.repository.repos.SalaEquipamientoRepository;
import upb.edu.atari.repository.repos.SalaRepository;
import upb.edu.atari.service.exception.RecursoNoEncontradoException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CatalogoSalaService {
    private final SalaRepository salas;
    private final SalaEquipamientoRepository equipamiento;

    public CatalogoSalaService(SalaRepository salas, SalaEquipamientoRepository equipamiento) {
        this.salas = salas;
        this.equipamiento = equipamiento;
    }

    public List<SalaResponse> listar(boolean incluirDeshabilitadas) {
        var catalogo = incluirDeshabilitadas ? salas.listar() : salas.listarHabilitadas();
        return catalogo.stream().map(SalaResponse::new).toList();
    }

    public FichaSalaResponse obtener(UUID salaId) {
        var sala = salas.buscar(salaId, LockModeType.NONE).orElseThrow(RecursoNoEncontradoException::new);
        return new FichaSalaResponse(sala, equipamiento.listarEquipamientoDeFicha(salaId));
    }
}
