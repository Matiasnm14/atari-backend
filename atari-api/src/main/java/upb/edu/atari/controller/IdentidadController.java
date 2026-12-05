package upb.edu.atari.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import upb.edu.atari.repository.dto.IdentidadResponse;
import upb.edu.atari.service.IdentidadService;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class IdentidadController {
    private final AuthenticationManager authenticationManager;
    private final IdentidadService identidad;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final LogoutHandler cerrarSesion;

    public IdentidadController(
            AuthenticationManager authenticationManager,
            IdentidadService identidad,
            SecurityContextRepository securityContextRepository,
            SessionAuthenticationStrategy sessionAuthenticationStrategy,
            LogoutHandler cerrarSesion
    ) {
        this.authenticationManager = authenticationManager;
        this.identidad = identidad;
        this.securityContextRepository = securityContextRepository;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.cerrarSesion = cerrarSesion;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public IdentidadResponse iniciarSesion(
            @Valid @RequestBody LoginRequest datos, HttpServletRequest request, HttpServletResponse response
    ) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(datos.codigoUniversitario(), datos.credencial())
        );
        var usuario = obtenerActiva((UUID) authentication.getPrincipal());
        sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return usuario;
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "sesionAtari")
    public IdentidadResponse obtenerSesion(@AuthenticationPrincipal UUID usuarioId) {
        return obtenerActiva(usuarioId);
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "sesionAtari")
    public ResponseEntity<Void> cerrarSesion(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication
    ) {
        cerrarSesion.logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }

    private IdentidadResponse obtenerActiva(UUID usuarioId) {
        return identidad.obtenerActiva(usuarioId)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("La sesión ya no está disponible."));
    }
}
