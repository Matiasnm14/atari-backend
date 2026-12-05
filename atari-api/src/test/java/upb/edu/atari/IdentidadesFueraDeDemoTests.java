package upb.edu.atari;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "atari.demo.claves.demo-e01=clave-de-prueba")
@ActiveProfiles("dev")
@Testcontainers
class IdentidadesFueraDeDemoTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15");

    @Autowired
    JdbcClient jdbc;

    @Test
    void devPorSiSoloNoCargaCuentasNiCredencialesFicticias() {
        var cuentas = jdbc.sql("select count(*) from usuarios_universitarios where codigo_universitario like 'DEMO-%'")
                .query(Long.class).single();
        var credenciales = jdbc.sql("select count(*) from credenciales_demo").query(Long.class).single();

        assertThat(cuentas).isZero();
        assertThat(credenciales).isZero();
    }

    @Test
    void devPorSiSoloNoCargaElCatalogoDeDemo() {
        var salas = jdbc.sql("select count(*) from salas").query(Long.class).single();
        assertThat(salas).isZero();
    }
}
