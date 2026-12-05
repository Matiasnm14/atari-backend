package upb.edu.atari;

import jakarta.servlet.http.Cookie;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.security.user.password=crud-test-password")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Testcontainers
class AtariApplicationTests {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15");

    @Autowired
    Flyway flyway;

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @Test
    void loadsSchemaAndPublishesOpenApi() throws Exception {
        assertThat(flyway.info().applied())
                .extracting(MigrationInfo::getVersion)
                .contains(MigrationVersion.fromVersion("1"), MigrationVersion.fromVersion("2"));

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Atari UPB"));
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void creaConsultaActualizaYEliminaEnLasDoceTablas() throws Exception {
        Cookie csrf = tokenCsrf();
        var usuario = comprobarCrud(csrf, "usuarios-universitarios", Map.of(
                "codigoUniversitario", "000A", "nombreCompleto", "Estudiante de prueba"),
                "nombreCompleto", "Estudiante actualizado");
        assertThat(usuario.json().get("activo").asBoolean()).isTrue();
        assertThat(usuario.json().get("codigoUniversitario").asText()).isEqualTo("000A");
        var verificadoEn = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
        var perfil = comprobarCrud(csrf, "perfiles-estudiante", Map.of(
                "usuarioId", usuario.id(), "verificadoEn", verificadoEn),
                "habilitacion", "habilitado");
        assertThat(perfil.ruta()).endsWith("/" + usuario.id());
        assertThat(perfil.json().get("habilitacion").asText()).isEqualTo("pendiente");

        var sala = comprobarCrud(csrf, "salas", Map.of(
                "codigo", "CRUD-A", "nombre", "Sala A", "ubicacion", "Campus", "capacidad", 4),
                "capacidad", 6);
        var equipo = comprobarCrud(csrf, "equipamientos", Map.of("nombre", "Monitor"),
                "nombre", "Monitor 24");
        var asignacion = comprobarCrud(csrf, "salas-equipamientos",
                Map.of("salaId", sala.id(), "equipamientoId", equipo.id()), "cantidad", 2);
        assertThat(asignacion.ruta()).endsWith("/" + sala.id() + "/" + equipo.id());
        assertThat(asignacion.json().get("cantidad").asInt()).isEqualTo(1);
        var horario = comprobarCrud(csrf, "horarios-sala", Map.of(
                "salaId", sala.id(), "diaSemana", 1, "abre", "09:00:00", "cierra", "12:00:00"),
                "diaSemana", 2);
        var cierre = comprobarCrud(csrf, "cierres-sala", Map.of(
                "salaId", sala.id(), "inicio", "2030-01-02T13:00:00Z", "fin", "2030-01-02T14:00:00Z",
                "motivo", "Limpieza", "registradoPor", usuario.id()), "motivo", "Mantenimiento");
        assertThat(cierre.json().hasNonNull("registradoEn")).isTrue();

        var politica = comprobarCrud(csrf, "politicas", Map.of(
                "vigenteDesde", Instant.now().plus(1, ChronoUnit.DAYS).toString(), "publicadoPor", usuario.id(),
                "duracionMaxMin", 60, "maxReservasPorPeriodo", 2, "periodo", "semana"),
                "duracionMaxMin", 90);
        assertThat(politica.json().get("periodo").asText()).isEqualTo("semana");
        Map<String, Object> datosReserva = Map.of(
                "estudianteId", usuario.id(), "salaId", sala.id(), "politicaReservaId", politica.id(),
                "inicio", "2030-01-02T15:00:00Z", "fin", "2030-01-02T16:00:00Z");
        var reserva = comprobarCrud(csrf, "reservas", datosReserva, "fin", "2030-01-02T16:30:00Z");
        assertThat(reserva.json().get("estado").asText()).isEqualTo("confirmada");
        assertThat(reserva.json().hasNonNull("confirmadaEn")).isTrue();
        assertThat(json.readTree(mvc.perform(gestor(get(reserva.ruta()), csrf))
                .andReturn().getResponse().getContentAsString()).get("codigoConstancia"))
                .isEqualTo(reserva.json().get("codigoConstancia"));

        var historial = comprobarCrud(csrf, "historial-reserva", Map.of(
                "reservaId", reserva.id(), "actorId", usuario.id(), "accion", "confirmacion",
                "despues", Map.of("estado", "confirmada", "salaId", sala.id())),
                "despues", Map.of("estado", "confirmada", "fin", "2030-01-02T16:30:00Z"));
        var incidencia = comprobarCrud(csrf, "incidencias-tecnicas", Map.of(
                "codigoCorrelacion", UUID.randomUUID().toString(), "reservaId", reserva.id(),
                "operacion", "confirmar", "codigoError", "ERROR_TEST"), "detalleSeguro", "Mensaje de prueba");
        var suspension = comprobarCrud(csrf, "suspensiones-estudiante", Map.of(
                "estudianteId", usuario.id(), "aplicadaPor", usuario.id(), "motivo", "Motivo de prueba",
                "inicio", "2030-02-01T00:00:00Z", "fin", "2030-02-03T00:00:00Z"),
                "motivo", "Motivo actualizado");

        mvc.perform(gestor(post("/api/gestion/reservas").content(json.writeValueAsString(datosReserva)), csrf))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RESERVA_SOLAPADA"));
        mvc.perform(gestor(delete(sala.ruta()), csrf))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("REFERENCIA_INVALIDA"));

        for (var registro : List.of(suspension, incidencia, historial, reserva, politica, cierre, horario,
                asignacion, equipo, sala, perfil, usuario)) {
            mvc.perform(gestor(delete(registro.ruta()), csrf)).andExpect(status().isNoContent());
            mvc.perform(gestor(get(registro.ruta()), csrf))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
        }
    }

    @Test
    void exigeAutenticacionYCsrfYValidaElCuerpo() throws Exception {
        var ruta = "/api/gestion/salas";
        mvc.perform(get(ruta + "/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
        mvc.perform(post(ruta).with(httpBasic("gestor", "crud-test-password")))
                .andExpect(status().isForbidden());
        mvc.perform(gestor(post(ruta).content("{}"), tokenCsrf()))
                .andExpect(status().isBadRequest());
    }

    private Cookie tokenCsrf() throws Exception {
        var cookie = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private MockHttpServletRequestBuilder gestor(MockHttpServletRequestBuilder request, Cookie csrf) {
        return request.with(httpBasic("gestor", "crud-test-password"))
                .cookie(csrf)
                .header("X-XSRF-TOKEN", csrf.getValue())
                .contentType(MediaType.APPLICATION_JSON);
    }

    private RegistroCreado comprobarCrud(
            Cookie csrf, String recurso, Map<String, Object> datos, String campo, Object nuevoValor
    ) throws Exception {
        MockHttpServletResponse creado = mvc.perform(gestor(
                        post("/api/gestion/" + recurso).content(json.writeValueAsString(datos)), csrf))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String ruta = URI.create(creado.getHeader("Location")).getPath();
        JsonNode resultado = json.readTree(creado.getContentAsString());
        mvc.perform(gestor(get(ruta), csrf)).andExpect(status().isOk());

        var actualizacion = new HashMap<>(datos);
        if ("perfiles-estudiante".equals(recurso)) {
            actualizacion.remove("usuarioId");
        }
        if ("salas-equipamientos".equals(recurso)) {
            actualizacion.remove("salaId");
            actualizacion.remove("equipamientoId");
        }
        actualizacion.put(campo, nuevoValor);
        mvc.perform(gestor(put(ruta).content(json.writeValueAsString(actualizacion)), csrf))
                .andExpect(status().isOk());
        String actualizado = mvc.perform(gestor(get(ruta), csrf))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(actualizado).get(campo)).isEqualTo(json.valueToTree(nuevoValor));
        return new RegistroCreado(ruta, resultado);
    }

    private record RegistroCreado(String ruta, JsonNode json) {
        String id() {
            return json.get("id").asText();
        }
    }
}
