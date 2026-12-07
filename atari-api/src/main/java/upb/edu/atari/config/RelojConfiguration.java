package upb.edu.atari.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class RelojConfiguration {
    @Bean
    Clock reloj() {
        return Clock.systemUTC();
    }
}
