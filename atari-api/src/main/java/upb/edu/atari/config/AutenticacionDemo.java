package upb.edu.atari.config;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import upb.edu.atari.repository.repos.DatosIdentidadDemoRepository;

import java.util.List;
import java.util.UUID;

@Component
@Profile({"demo", "test"})
class AutenticacionDemo implements AuthenticationProvider {
    private final DatosIdentidadDemoRepository datos;
    private final Pbkdf2PasswordEncoder encoder;
    private final String hashDeRespaldo;

    AutenticacionDemo(DatosIdentidadDemoRepository datos, Pbkdf2PasswordEncoder encoder) {
        this.datos = datos;
        this.encoder = encoder;
        this.hashDeRespaldo = encoder.encode(UUID.randomUUID().toString());
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        try {
            var credencial = datos.buscarCredencialActiva(authentication.getName());
            String hash = credencial.map(DatosIdentidadDemoRepository.Credencial::hash).orElse(hashDeRespaldo);
            if (!encoder.matches((String) authentication.getCredentials(), hash) || credencial.isEmpty()) {
                throw new BadCredentialsException("El código o la credencial no son válidos.");
            }
            return UsernamePasswordAuthenticationToken.authenticated(credencial.get().usuarioId(), null, List.of());
        } catch (DataAccessException | TransactionException error) {
            throw new AuthenticationServiceException("La fuente de identidad no está disponible.", error);
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
