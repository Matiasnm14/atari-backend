package upb.edu.atari.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import upb.edu.atari.repository.repos.DatosIdentidadDemoRepository;
import upb.edu.atari.repository.repos.DatosSalasDemoRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;

@Configuration(proxyBeanMethods = false)
@Profile({"demo", "test"})
class DatosDemoConfiguration {
    @Bean
    ApplicationRunner cargarSalasDemo(DatosSalasDemoRepository salas) {
        return argumentos -> salas.cargar();
    }

    @Bean
    Pbkdf2PasswordEncoder encoderDemo() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean
    ApplicationRunner cargarIdentidadesDemo(
            DatosIdentidadDemoRepository datos, Pbkdf2PasswordEncoder encoder, Environment environment
    ) {
        return argumentos -> {
            var hashes = new HashMap<String, String>();
            for (var codigo : List.of("DEMO-G01", "DEMO-E01", "DEMO-E02", "DEMO-E03")) {
                var clave = environment.getProperty("atari.demo.claves." + codigo.toLowerCase(Locale.ROOT), "");
                if (!clave.isBlank()) {
                    hashes.put(codigo, encoder.encode(clave));
                }
            }
            datos.cargar(hashes);
        };
    }
}
