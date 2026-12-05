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
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import upb.edu.atari.repository.repos.DatosIdentidadDemoRepository;
import upb.edu.atari.repository.repos.DatosSalasDemoRepository;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "atari.demo.claves.demo-g01=clave-gestor-prueba",
        "atari.demo.claves.demo-e01=clave-estudiante-prueba",
        "atari.demo.claves.demo-e02=clave-estudiante-alternativa",
        "atari.demo.claves.demo-e03=clave-demo-adicional"
})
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

    @Autowired
    JdbcClient jdbc;

    @Autowired
    DatosSalasDemoRepository salasDemo;

    @MockitoSpyBean
    DatosIdentidadDemoRepository identidadesDemo;

    @Test
    void loadsSchemaAndPublishesOpenApi() throws Exception {
        assertThat(flyway.info().applied())
                .extracting(MigrationInfo::getVersion)
                .contains(MigrationVersion.fromVersion("1"), MigrationVersion.fromVersion("2"),
                        MigrationVersion.fromVersion("3"));

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Atari UPB"));
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void creaConsultaActualizaYEliminaEnLasDoceTablas() throws Exception {
        SesionPrueba sesion = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var usuario = comprobarCrud(sesion, "usuarios-universitarios", Map.of(
                "codigoUniversitario", "000A", "nombreCompleto", "Estudiante de prueba"),
                "nombreCompleto", "Estudiante actualizado");
        assertThat(usuario.json().get("activo").asBoolean()).isTrue();
        assertThat(usuario.json().get("codigoUniversitario").asText()).isEqualTo("000A");
        var verificadoEn = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
        var perfil = comprobarCrud(sesion, "perfiles-estudiante", Map.of(
                "usuarioId", usuario.id(), "verificadoEn", verificadoEn),
                "habilitacion", "habilitado");
        assertThat(perfil.ruta()).endsWith("/" + usuario.id());
        assertThat(perfil.json().get("habilitacion").asText()).isEqualTo("pendiente");

        var sala = comprobarCrud(sesion, "salas", Map.of(
                "codigo", "CRUD-A", "nombre", "Sala A", "ubicacion", "Campus", "capacidad", 4),
                "capacidad", 6);
        var equipo = comprobarCrud(sesion, "equipamientos", Map.of("nombre", "Monitor"),
                "nombre", "Monitor 24");
        var asignacion = comprobarCrud(sesion, "salas-equipamientos",
                Map.of("salaId", sala.id(), "equipamientoId", equipo.id()), "cantidad", 2);
        assertThat(asignacion.ruta()).endsWith("/" + sala.id() + "/" + equipo.id());
        assertThat(asignacion.json().get("cantidad").asInt()).isEqualTo(1);
        var horario = comprobarCrud(sesion, "horarios-sala", Map.of(
                "salaId", sala.id(), "diaSemana", 1, "abre", "09:00:00", "cierra", "13:00:00"),
                "diaSemana", 3);
        var cierre = comprobarCrud(sesion, "cierres-sala", Map.of(
                "salaId", sala.id(), "inicio", "2030-01-02T13:00:00Z", "fin", "2030-01-02T14:00:00Z",
                "motivo", "Limpieza", "registradoPor", usuario.id()), "motivo", "Mantenimiento");
        assertThat(cierre.json().hasNonNull("registradoEn")).isTrue();

        var politica = comprobarCrud(sesion, "politicas", Map.of(
                "vigenteDesde", Instant.now().plus(1, ChronoUnit.DAYS).toString(), "publicadoPor", usuario.id(),
                "duracionMaxMin", 60, "maxReservasPorPeriodo", 2, "periodo", "semana"),
                "duracionMaxMin", 90);
        assertThat(politica.json().get("periodo").asText()).isEqualTo("semana");
        Map<String, Object> datosReserva = Map.of(
                "estudianteId", usuario.id(), "salaId", sala.id(), "politicaReservaId", politica.id(),
                "inicio", "2030-01-02T15:00:00Z", "fin", "2030-01-02T16:00:00Z");
        var datosNoHabilitado = new HashMap<>(datosReserva);
        datosNoHabilitado.put("estudianteId", sesion.id());
        mvc.perform(autenticado(post("/api/gestion/reservas")
                        .content(json.writeValueAsString(datosNoHabilitado)), sesion))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ESTUDIANTE_NO_HABILITADO"));

        var reserva = comprobarCrud(sesion, "reservas", datosReserva, "fin", "2030-01-02T16:30:00Z");
        assertThat(reserva.json().get("estado").asText()).isEqualTo("confirmada");
        assertThat(reserva.json().hasNonNull("confirmadaEn")).isTrue();
        assertThat(json.readTree(mvc.perform(autenticado(get(reserva.ruta()), sesion))
                .andReturn().getResponse().getContentAsString()).get("codigoConstancia"))
                .isEqualTo(reserva.json().get("codigoConstancia"));

        var historial = comprobarCrud(sesion, "historial-reserva", Map.of(
                "reservaId", reserva.id(), "actorId", usuario.id(), "accion", "confirmacion",
                "despues", Map.of("estado", "confirmada", "salaId", sala.id())),
                "despues", Map.of("estado", "confirmada", "fin", "2030-01-02T16:30:00Z"));
        var incidencia = comprobarCrud(sesion, "incidencias-tecnicas", Map.of(
                "codigoCorrelacion", UUID.randomUUID().toString(), "reservaId", reserva.id(),
                "operacion", "confirmar", "codigoError", "ERROR_TEST"), "detalleSeguro", "Mensaje de prueba");
        var suspension = comprobarCrud(sesion, "suspensiones-estudiante", Map.of(
                "estudianteId", usuario.id(), "aplicadaPor", usuario.id(), "motivo", "Motivo de prueba",
                "inicio", "2030-02-01T00:00:00Z", "fin", "2030-02-03T00:00:00Z"),
                "motivo", "Motivo actualizado");

        mvc.perform(autenticado(post("/api/gestion/reservas").content(json.writeValueAsString(datosReserva)), sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RESERVA_SOLAPADA"));
        mvc.perform(autenticado(delete(sala.ruta()), sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("REFERENCIA_INVALIDA"));

        for (var registro : List.of(suspension, incidencia, historial, reserva, politica, cierre, horario,
                asignacion, equipo, sala, perfil, usuario)) {
            mvc.perform(autenticado(delete(registro.ruta()), sesion)).andExpect(status().isNoContent());
            mvc.perform(autenticado(get(registro.ruta()), sesion))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
        }
    }

    @Test
    void exigeAutenticacionYCsrfYValidaElCuerpo() throws Exception {
        var ruta = "/api/gestion/salas";
        mvc.perform(get(ruta + "/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
        var sesion = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        mvc.perform(post(ruta).session(sesion.http()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));
        mvc.perform(autenticado(post(ruta).content("{}"), sesion))
                .andExpect(status().isBadRequest());
    }

    @Test
    void distingueSesionDeHabilitacionYPermisos() throws Exception {
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        mvc.perform(autenticado(get("/api/auth/me"), estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoUniversitario").value("DEMO-E01"))
                .andExpect(jsonPath("$.habilitacion").value("habilitado"))
                .andExpect(jsonPath("$.puedeReservar").value(true))
                .andExpect(jsonPath("$.esGestor").value(false));
        mvc.perform(autenticado(get("/api/gestion/salas/" + UUID.randomUUID()), estudiante))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        mvc.perform(autenticado(post("/api/auth/logout"), estudiante))
                .andExpect(status().isNoContent());
        assertThat(estudiante.http().isInvalid()).isTrue();
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        mvc.perform(autenticado(get("/api/auth/me"), gestor))
                .andExpect(jsonPath("$.esGestor").value(true));
        jdbc.sql("update usuarios_universitarios set es_gestor = false where codigo_universitario = 'DEMO-G01'")
                .update();
        try {
            mvc.perform(autenticado(get("/api/gestion/salas/" + UUID.randomUUID()), gestor))
                    .andExpect(status().isForbidden());
        } finally {
            jdbc.sql("update usuarios_universitarios set es_gestor = true where codigo_universitario = 'DEMO-G01'")
                    .update();
        }
    }

    @Test
    void distingueCredencialIncorrectaDeFuenteNoDisponible() throws Exception {
        var csrf = tokenCsrf();
        mvc.perform(conCsrf(post("/api/auth/login"), csrf)
                        .content(datosLogin("DEMO-E01", "incorrecta")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"))
                .andExpect(result -> assertThat(result.getRequest().getSession(false)).isNull());
        mvc.perform(conCsrf(post("/api/auth/login"), csrf)
                        .content(datosLogin("DEMO-DESCONOCIDO", "clave-estudiante-prueba")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"))
                .andExpect(result -> assertThat(result.getRequest().getSession(false)).isNull());

        doThrow(new DataAccessResourceFailureException("Detalle interno de prueba"))
                .when(identidadesDemo).buscarCredencialActiva("DEMO-E02");
        mvc.perform(conCsrf(post("/api/auth/login"), csrf)
                        .content(datosLogin("DEMO-E02", "clave-estudiante-alternativa")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("FUENTE_IDENTIDAD_NO_DISPONIBLE"))
                .andExpect(jsonPath("$.detail").value("No se pudo consultar la fuente de identidad. Intenta más tarde."));
    }

    @Test
    void estudiantesDeAmbasSedesInicianSesionYReservan() throws Exception {
        var laPaz = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var santaCruz = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        for (var estudiante : List.of(laPaz, santaCruz)) {
            mvc.perform(autenticado(get("/api/auth/me"), estudiante))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.habilitacion").value("habilitado"))
                    .andExpect(jsonPath("$.puedeReservar").value(true));
            mvc.perform(autenticado(post("/api/gestion/salas").content("{}"), estudiante))
                    .andExpect(status().isForbidden());
        }
        var hashes = jdbc.sql("""
                select hash_contrasena from credenciales_demo where usuario_id in (:ids)
                """).param("ids", List.of(UUID.fromString(laPaz.id()), UUID.fromString(santaCruz.id())))
                .query(String.class).list();
        assertThat(hashes).hasSize(2).doesNotContain("clave-estudiante-prueba", "clave-estudiante-alternativa");

        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        UUID salaId = UUID.randomUUID();
        UUID politicaId = UUID.randomUUID();
        jdbc.sql("""
                insert into salas (id, codigo, nombre, ubicacion, capacidad)
                values (:id, 'HU01', 'Sala de prueba HU-01', 'Campus', 4)
                """).param("id", salaId).update();
        jdbc.sql("""
                insert into politicas_reserva (id, vigente_desde, publicado_en, publicado_por)
                values (:id, now() - interval '1 minute', now() - interval '1 minute', :gestor)
                """).param("id", politicaId).param("gestor", UUID.fromString(gestor.id())).update();
        try {
            LocalDate fecha = LocalDate.now(ZoneId.of("America/La_Paz")).plusDays(1);
            Instant inicio = fecha.atTime(10, 0).atZone(ZoneId.of("America/La_Paz")).toInstant();
            jdbc.sql("""
                    insert into horarios_sala (id, sala_id, dia_semana, abre, cierra)
                    values (:id, :salaId, :dia, '09:00', '13:00')
                    """).param("id", UUID.randomUUID()).param("salaId", salaId)
                    .param("dia", fecha.getDayOfWeek().getValue()).update();
            Instant medio = inicio.plus(1, ChronoUnit.HOURS);
            var solicitudLaPaz = Map.of("salaId", salaId.toString(), "inicio", inicio.toString(),
                    "fin", medio.toString(), "estudianteId", santaCruz.id());
            mvc.perform(autenticado(post("/api/reservas")
                            .content(json.writeValueAsString(solicitudLaPaz)), laPaz))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.estudianteId").value(laPaz.id()))
                    .andExpect(jsonPath("$.politicaReservaId").value(politicaId.toString()));
            var solicitudSantaCruz = Map.of("salaId", salaId.toString(), "inicio", medio.toString(),
                    "fin", medio.plus(1, ChronoUnit.HOURS).toString());
            mvc.perform(autenticado(post("/api/reservas")
                            .content(json.writeValueAsString(solicitudSantaCruz)), santaCruz))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.estudianteId").value(santaCruz.id()));
            assertThat(jdbc.sql("select estudiante_id from reservas where sala_id = :salaId")
                    .param("salaId", salaId).query(UUID.class).list())
                    .containsExactlyInAnyOrder(UUID.fromString(laPaz.id()), UUID.fromString(santaCruz.id()));
        } finally {
            jdbc.sql("delete from reservas where sala_id = :id").param("id", salaId).update();
            jdbc.sql("delete from horarios_sala where sala_id = :id").param("id", salaId).update();
            jdbc.sql("delete from politicas_reserva where id = :id").param("id", politicaId).update();
            jdbc.sql("delete from salas where id = :id").param("id", salaId).update();
        }
    }

    @Test
    void precargaLasDoceSalasDeLaDemoSinDuplicarlas() throws Exception {
        salasDemo.cargar();
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var datos = mvc.perform(autenticado(get("/api/gestion/salas"), gestor))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var catalogo = json.readTree(datos);
        var esperadas = new HashMap<String, String>();
        for (char letra = 'A'; letra <= 'H'; letra++) {
            esperadas.put("P2-" + letra, "Sala de estudio " + letra);
        }
        for (char letra = 'A'; letra <= 'D'; letra++) {
            esperadas.put("BIB-" + letra, "Sala de lectura " + letra);
        }
        int cargadas = 0;
        for (var sala : catalogo) {
            String codigo = sala.get("codigo").asText();
            if (esperadas.containsKey(codigo)) {
                cargadas++;
                assertThat(sala.get("nombre").asText()).isEqualTo(esperadas.remove(codigo));
                assertThat(sala.get("ubicacion").asText()).isEqualTo(codigo.startsWith("P2") ? "Piso 2" : "Biblioteca");
                assertThat(sala.get("capacidad").asInt()).isEqualTo(6);
            }
        }
        assertThat(esperadas).isEmpty();
        assertThat(cargadas).isEqualTo(12);
        assertThat(jdbc.sql("select count(*) from salas where codigo like 'P2-%' or codigo like 'BIB-%'")
                .query(Long.class).single()).isEqualTo(12);
    }

    @Test
    void gestorVeAdvertenciasYLosCambiosAfectanLaDisponibilidadSinCancelarReservas() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var fecha = LocalDate.now(ZoneId.of("America/La_Paz")).plusDays(1);
        var datosSala = new HashMap<>(Map.of("codigo", "HU02", "nombre", "Sala de prueba HU-02",
                "ubicacion", "Piso 2", "capacidad", 6, "habilitada", true));
        var sala = crearGestion("/api/gestion/salas", datosSala, gestor);
        var salaId = sala.get("id").asText();
        var horarios = new HashMap<>(Map.of("salaId", salaId, "diaSemana", fecha.getDayOfWeek().getValue(),
                "abre", "09:00", "cierra", "17:00"));
        var horario = crearGestion("/api/gestion/horarios-sala", horarios, gestor);
        var horarioRuta = "/api/gestion/horarios-sala/" + horario.get("id").asText();
        var politicaId = UUID.randomUUID();
        jdbc.sql("""
                insert into politicas_reserva (id, vigente_desde, publicado_en, publicado_por)
                values (:id, now() - interval '1 minute', now() - interval '1 minute', :gestor)
                """).param("id", politicaId).param("gestor", UUID.fromString(gestor.id())).update();
        try {
            var primera = confirmarSala(estudiante, salaId, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            var primeraId = primera.get("id").asText();
            var rutaCierres = "/api/gestion/cierres-sala";
            var cierre = json.writeValueAsString(Map.of("salaId", salaId, "inicio", fecha + "T10:30:00-04:00",
                    "fin", fecha + "T12:00:00-04:00", "motivo", "Mantenimiento de prueba",
                    "registradoPor", estudiante.id()));
            mvc.perform(autenticado(post(rutaCierres).content(cierre), estudiante))
                    .andExpect(status().isForbidden());
            mvc.perform(autenticado(post("/api/gestion/horarios-sala").content(json.writeValueAsString(horarios)), estudiante))
                    .andExpect(status().isForbidden());
            mvc.perform(autenticado(post(rutaCierres).content(cierre), gestor))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("RESERVAS_AFECTADAS"))
                    .andExpect(jsonPath("$.reservasAfectadas[0].id").value(primeraId));
            mvc.perform(autenticado(get(rutaCierres).param("salaId", salaId), gestor))
                    .andExpect(jsonPath("$.length()").value(0));

            var segunda = confirmarSala(estudiante, salaId, fecha + "T11:00:00-04:00", fecha + "T11:30:00-04:00");
            var segundaId = segunda.get("id").asText();
            mvc.perform(autenticado(post(rutaCierres).param("reservasAceptadas", primeraId).content(cierre), gestor))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.reservasAfectadas.length()").value(2));
            var guardado = mvc.perform(autenticado(post(rutaCierres)
                            .param("reservasAceptadas", primeraId, segundaId).content(cierre), gestor))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.registradoPor").value(gestor.id()))
                    .andReturn().getResponse().getContentAsString();
            var cierreId = json.readTree(guardado).get("id").asText();

            var disponibilidad = "/api/salas/" + salaId + "/disponibilidad";
            mvc.perform(autenticado(post("/api/reservas")
                            .content(solicitudSala(salaId, fecha + "T14:00:00-04:00", fecha + "T13:00:00-04:00")), estudiante))
                    .andExpect(status().is(422))
                    .andExpect(jsonPath("$.codigo").value("DATOS_INCONSISTENTES"));
            mvc.perform(autenticado(get(disponibilidad).param("fecha", fecha.toString()), estudiante))
                    .andExpect(jsonPath("$.franjas[2].estado").value("OCUPADA"))
                    .andExpect(jsonPath("$.franjas[3].estado").value("NO_HABILITADA"))
                    .andExpect(jsonPath("$.franjas[4].estado").value("LIBRE"));
            mvc.perform(autenticado(post("/api/reservas")
                            .content(solicitudSala(salaId, fecha + "T11:30:00-04:00", fecha + "T12:00:00-04:00")), estudiante))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("SALA_NO_DISPONIBLE"));
            mvc.perform(autenticado(delete(rutaCierres + "/" + cierreId), gestor))
                    .andExpect(status().isNoContent());

            horarios.put("abre", "12:00");
            String horarioReducido = json.writeValueAsString(horarios);
            mvc.perform(autenticado(put(horarioRuta).content(horarioReducido), gestor))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.reservasAfectadas.length()").value(2));
            mvc.perform(autenticado(put(horarioRuta).param("reservasAceptadas", primeraId, segundaId)
                            .content(horarioReducido), gestor))
                    .andExpect(status().isOk());
            mvc.perform(autenticado(get(disponibilidad).param("fecha", fecha.toString()), estudiante))
                    .andExpect(jsonPath("$.franjas[0].estado").value("NO_HABILITADA"))
                    .andExpect(jsonPath("$.franjas[1].estado").value("LIBRE"));

            datosSala.put("habilitada", false);
            var rutaSala = "/api/gestion/salas/" + salaId;
            mvc.perform(autenticado(put(rutaSala).content(json.writeValueAsString(datosSala)), gestor))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.reservasAfectadas.length()").value(2));
            mvc.perform(autenticado(put(rutaSala).param("reservasAceptadas", primeraId, segundaId)
                            .content(json.writeValueAsString(datosSala)), gestor))
                    .andExpect(status().isOk());
            mvc.perform(autenticado(get(disponibilidad).param("fecha", fecha.toString()), estudiante))
                    .andExpect(jsonPath("$.franjas.length()").value(1))
                    .andExpect(jsonPath("$.franjas[0].estado").value("NO_HABILITADA"));
            datosSala.put("habilitada", true);
            mvc.perform(autenticado(put(rutaSala).content(json.writeValueAsString(datosSala)), gestor))
                    .andExpect(status().isOk());
            mvc.perform(autenticado(get(disponibilidad).param("fecha", fecha.toString()), estudiante))
                    .andExpect(jsonPath("$.franjas[1].estado").value("LIBRE"));

            assertThat(jdbc.sql("""
                    select count(*) from reservas where sala_id = :id and estado = 'confirmada'
                    """).param("id", UUID.fromString(salaId)).query(Long.class).single()).isEqualTo(2);
        } finally {
            UUID id = UUID.fromString(salaId);
            jdbc.sql("delete from reservas where sala_id = :id").param("id", id).update();
            jdbc.sql("delete from cierres_sala where sala_id = :id").param("id", id).update();
            jdbc.sql("delete from horarios_sala where sala_id = :id").param("id", id).update();
            jdbc.sql("delete from salas where id = :id").param("id", id).update();
            jdbc.sql("delete from politicas_reserva where id = :id").param("id", politicaId).update();
        }
    }

    private JsonNode crearGestion(String ruta, Map<String, ?> datos, SesionPrueba gestor) throws Exception {
        var contenido = mvc.perform(autenticado(post(ruta).content(json.writeValueAsString(datos)), gestor))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(contenido);
    }

    private JsonNode confirmarSala(SesionPrueba estudiante, String salaId, String inicio, String fin) throws Exception {
        var contenido = mvc.perform(autenticado(post("/api/reservas")
                        .content(solicitudSala(salaId, inicio, fin)), estudiante))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(contenido);
    }

    private String solicitudSala(String salaId, String inicio, String fin) {
        return json.writeValueAsString(Map.of("salaId", salaId, "inicio", inicio, "fin", fin));
    }

    @Test
    void rechazaConfirmacionSinSesionSinPerfilOConCuentaInactiva() throws Exception {
        var cuerpo = json.writeValueAsString(Map.of("salaId", UUID.randomUUID().toString(),
                "inicio", "2030-01-02T15:00:00Z", "fin", "2030-01-02T16:00:00Z"));
        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SIN_SESION"));
        mvc.perform(conCsrf(post("/api/reservas"), tokenCsrf()).content(cuerpo))
                .andExpect(status().isUnauthorized());

        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        mvc.perform(autenticado(get("/api/auth/me"), gestor))
                .andExpect(jsonPath("$.puedeReservar").value(false));
        mvc.perform(autenticado(post("/api/reservas").content(cuerpo), gestor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ESTUDIANTE_NO_HABILITADO"));

        var estudiante = iniciarSesion("DEMO-E03", "clave-demo-adicional");
        var estudianteId = UUID.fromString(estudiante.id());
        jdbc.sql("update perfiles_estudiante set habilitacion = 'no_habilitado' where usuario_id = :id")
                .param("id", estudianteId).update();
        try {
            mvc.perform(autenticado(get("/api/auth/me"), estudiante))
                    .andExpect(jsonPath("$.habilitacion").value("no_habilitado"))
                    .andExpect(jsonPath("$.puedeReservar").value(false));
            mvc.perform(autenticado(post("/api/reservas").content(cuerpo), estudiante))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ESTUDIANTE_NO_HABILITADO"));
        } finally {
            jdbc.sql("update perfiles_estudiante set habilitacion = 'habilitado' where usuario_id = :id")
                    .param("id", estudianteId).update();
        }

        jdbc.sql("update usuarios_universitarios set activo = false where id = :id")
                .param("id", estudianteId).update();
        try {
            mvc.perform(conCsrf(post("/api/auth/login"), tokenCsrf())
                            .content(datosLogin("DEMO-E03", "clave-demo-adicional")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(result -> assertThat(result.getRequest().getSession(false)).isNull());
            mvc.perform(autenticado(get("/api/auth/me"), estudiante)).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(post("/api/reservas").content(cuerpo), estudiante))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ESTUDIANTE_NO_HABILITADO"));
        } finally {
            jdbc.sql("update usuarios_universitarios set activo = true where id = :id")
                    .param("id", estudianteId).update();
        }
    }

    private SesionPrueba iniciarSesion(String codigo, String clave) throws Exception {
        var csrf = tokenCsrf();
        var sesion = new MockHttpSession();
        String idAnterior = sesion.getId();
        var resultado = mvc.perform(conCsrf(post("/api/auth/login"), csrf)
                        .session(sesion)
                        .with(request -> {
                            request.setRequestedSessionId(idAnterior);
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .content(datosLogin(codigo, clave)))
                .andExpect(status().isOk())
                .andReturn();
        var autenticada = (MockHttpSession) resultado.getRequest().getSession(false);
        assertThat(autenticada).isNotNull();
        assertThat(autenticada.getId()).isNotEqualTo(idAnterior);
        assertThat(resultado.getResponse().getCookies())
                .anyMatch(cookie -> "XSRF-TOKEN".equals(cookie.getName()) && cookie.getMaxAge() == 0);
        var nuevoCsrf = tokenCsrf();
        assertThat(nuevoCsrf.getValue()).isNotEqualTo(csrf.getValue());
        return new SesionPrueba(autenticada, nuevoCsrf,
                json.readTree(resultado.getResponse().getContentAsString()).get("usuarioId").asText());
    }

    private String datosLogin(String codigo, String clave) {
        return json.writeValueAsString(Map.of("codigoUniversitario", codigo, "credencial", clave));
    }

    private Cookie tokenCsrf() throws Exception {
        var cookie = mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private MockHttpServletRequestBuilder autenticado(MockHttpServletRequestBuilder request, SesionPrueba sesion) {
        return conCsrf(request.session(sesion.http()), sesion.csrf());
    }

    private MockHttpServletRequestBuilder conCsrf(MockHttpServletRequestBuilder request, Cookie csrf) {
        return request
                .cookie(csrf)
                .header("X-XSRF-TOKEN", csrf.getValue())
                .contentType(MediaType.APPLICATION_JSON);
    }

    private record SesionPrueba(MockHttpSession http, Cookie csrf, String id) {
    }

    private RegistroCreado comprobarCrud(
            SesionPrueba sesion, String recurso, Map<String, Object> datos, String campo, Object nuevoValor
    ) throws Exception {
        MockHttpServletResponse creado = mvc.perform(autenticado(
                        post("/api/gestion/" + recurso).content(json.writeValueAsString(datos)), sesion))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String ruta = URI.create(creado.getHeader("Location")).getPath();
        JsonNode resultado = json.readTree(creado.getContentAsString());
        mvc.perform(autenticado(get(ruta), sesion)).andExpect(status().isOk());

        var actualizacion = new HashMap<>(datos);
        if ("perfiles-estudiante".equals(recurso)) {
            actualizacion.remove("usuarioId");
        }
        if ("salas-equipamientos".equals(recurso)) {
            actualizacion.remove("salaId");
            actualizacion.remove("equipamientoId");
        }
        actualizacion.put(campo, nuevoValor);
        mvc.perform(autenticado(put(ruta).content(json.writeValueAsString(actualizacion)), sesion))
                .andExpect(status().isOk());
        String actualizado = mvc.perform(autenticado(get(ruta), sesion))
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
