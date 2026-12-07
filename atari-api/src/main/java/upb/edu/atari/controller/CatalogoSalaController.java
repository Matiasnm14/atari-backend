package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.FichaSalaResponse;
import upb.edu.atari.repository.dto.SalaResponse;
import upb.edu.atari.service.CatalogoSalaService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/salas")
@SecurityRequirement(name = "sesionAtari")
public class CatalogoSalaController {
    private final CatalogoSalaService catalogo;

    public CatalogoSalaController(CatalogoSalaService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public List<SalaResponse> listar(@RequestParam(defaultValue = "false") boolean incluirDeshabilitadas) {
        return catalogo.listar(incluirDeshabilitadas);
    }

    @GetMapping("/{id}")
    public FichaSalaResponse obtener(@PathVariable UUID id) {
        return catalogo.obtener(id);
    }
}
