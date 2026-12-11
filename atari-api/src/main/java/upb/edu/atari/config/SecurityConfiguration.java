package upb.edu.atari.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.CompositeLogoutHandler;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfLogoutHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import tools.jackson.databind.json.JsonMapper;
import upb.edu.atari.service.IdentidadService;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    @Bean
    AuthenticationManager authenticationManager(List<AuthenticationProvider> providers) {
        if (providers.isEmpty()) {
            return authentication -> {
                throw new AuthenticationServiceException("La fuente de identidad no está disponible.");
            };
        }
        return new ProviderManager(providers);
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    CookieCsrfTokenRepository csrfTokenRepository(@Value("${server.servlet.session.cookie.secure}") boolean secure) {
        var tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokens.setCookieCustomizer(cookie -> cookie.sameSite("Lax").secure(secure));
        return tokens;
    }

    @Bean
    SessionAuthenticationStrategy sessionAuthenticationStrategy(CookieCsrfTokenRepository tokens) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(tokens)
        ));
    }

    @Bean
    LogoutHandler cerrarSesion(SecurityContextRepository contextos, CookieCsrfTokenRepository tokens) {
        var contexto = new SecurityContextLogoutHandler();
        contexto.setSecurityContextRepository(contextos);
        return new CompositeLogoutHandler(
                contexto, new CsrfLogoutHandler(tokens), new CookieClearingLogoutHandler("JSESSIONID")
        );
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http, Environment environment, IdentidadService identidad, JsonMapper json,
            SecurityContextRepository contextos, CookieCsrfTokenRepository tokens
    ) {
        boolean crudDisponible = environment.matchesProfiles("dev", "demo", "test");
        var confirmarReserva = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/reservas");
        var cancelarReserva = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/reservas/{id}/cancelacion");
        var modificarReserva = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.PATCH, "/api/reservas/{id}");
        var reportarIncidencia = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/salas/{id}/incidencias");
        var csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName(null);

        return http.securityContext(context -> context.securityContextRepository(contextos))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .csrf(csrf -> csrf.csrfTokenRepository(tokens).csrfTokenRequestHandler(csrfRequestHandler))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) ->
                                responder(json, response, HttpStatus.UNAUTHORIZED, "SIN_SESION",
                                        "Inicia sesión para continuar."))
                        .accessDeniedHandler((request, response, error) -> {
                            if (error instanceof CsrfException && (confirmarReserva.matches(request)
                                    || cancelarReserva.matches(request) || modificarReserva.matches(request)
                                    || reportarIncidencia.matches(request))
                                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                                responder(json, response, HttpStatus.UNAUTHORIZED, "SIN_SESION",
                                        "Inicia sesión para continuar.");
                            } else if (error instanceof CsrfException) {
                                responder(json, response, HttpStatus.FORBIDDEN, "CSRF_INVALIDO",
                                        "Obtén un token CSRF vigente y vuelve a intentar.");
                            } else {
                                responder(json, response, HttpStatus.FORBIDDEN, "ACCESO_DENEGADO",
                                        "La cuenta no tiene permisos para esta operación.");
                            }
                        }))
                .authorizeHttpRequests(requests -> {
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/api/salud", "/swagger-ui.html", "/swagger-ui/**",
                                    "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                            .requestMatchers(HttpMethod.POST, "/api/auth/logout").authenticated()
                            .requestMatchers(HttpMethod.GET, "/api/salas", "/api/salas/*",
                                    "/api/salas/*/disponibilidad").authenticated()
                            .requestMatchers(HttpMethod.GET, "/api/reservas", "/api/reservas/*/constancia",
                                    "/api/reservas/*/disponibilidad")
                            .access((authentication, context) -> new AuthorizationDecision(
                                    authentication.get().getPrincipal() instanceof UUID usuarioId
                                            && identidad.obtenerActiva(usuarioId)
                                            .filter(cuenta -> cuenta.habilitacion() != null).isPresent()))
                            .requestMatchers(confirmarReserva, cancelarReserva, modificarReserva, reportarIncidencia).authenticated();
                    if (crudDisponible) {
                        requests.requestMatchers("/api/gestion/**").access((authentication, context) ->
                                new AuthorizationDecision(authentication.get().getPrincipal() instanceof UUID usuarioId
                                        && identidad.esGestorActivo(usuarioId)));
                    }
                    requests.anyRequest().denyAll();
                })
                .build();
    }

    private void responder(JsonMapper json, HttpServletResponse response, HttpStatus estado,
                           String codigo, String detalle) throws IOException {
        var problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setProperty("codigo", codigo);
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(response.getOutputStream(), problema);
    }
}
