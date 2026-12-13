package upb.edu.atari;

import jakarta.servlet.http.Cookie;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import upb.edu.atari.repository.dto.ConstanciaReservaResponse;
import upb.edu.atari.repository.dto.SalaResponse;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse;
import upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Franja;
import upb.edu.atari.repository.entity.IncidenciaTecnica;
import upb.edu.atari.repository.entity.Reserva;
import upb.edu.atari.repository.enums.EstadoReserva;
import upb.edu.atari.repository.repos.DatosIdentidadDemoRepository;
import upb.edu.atari.repository.repos.DatosSalasDemoRepository;
import upb.edu.atari.repository.repos.HistorialReservaRepository;
import upb.edu.atari.repository.repos.IncidenciaTecnicaRepository;
import upb.edu.atari.repository.repos.ReservaRepository;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.LIBRE;
import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.NO_HABILITADA;
import static upb.edu.atari.repository.dto.DisponibilidadSalaResponse.Estado.OCUPADA;

@SpringBootTest(properties = {
        "atari.demo.claves.demo-g01=clave-gestor-prueba",
        "atari.demo.claves.demo-e01=clave-estudiante-prueba",
        "atari.demo.claves.demo-e02=clave-estudiante-alternativa",
        "atari.demo.claves.demo-e03=clave-demo-adicional",
        "atari.disponibilidad.duracion-franja-minutos=30"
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

    @MockitoSpyBean
    JdbcClient jdbc;

    @Autowired
    DatosSalasDemoRepository salasDemo;

    @MockitoSpyBean
    DatosIdentidadDemoRepository identidadesDemo;

    @MockitoSpyBean
    ReservaRepository reservasPersistidas;

    @MockitoSpyBean
    HistorialReservaRepository historialPersistido;

    @MockitoSpyBean
    IncidenciaTecnicaRepository incidenciasPersistidas;

    @MockitoBean
    Clock reloj;

    @BeforeEach
    void configurarReloj() {
        when(reloj.instant()).thenAnswer(invocacion -> Instant.now());
    }

    @Test
    void loadsSchemaAndPublishesOpenApi() throws Exception {
        assertThat(flyway.info().applied())
                .extracting(MigrationInfo::getVersion)
                .contains(MigrationVersion.fromVersion("1"), MigrationVersion.fromVersion("2"),
                        MigrationVersion.fromVersion("3"), MigrationVersion.fromVersion("4"), MigrationVersion.fromVersion("5"));

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Atari UPB"));
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void creaConsultaActualizaYEliminaRecursosDelCatalogoYSoporte() throws Exception {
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
        var reservaId = UUID.randomUUID();
        jdbc.sql("""
                insert into reservas (id, codigo_constancia, estudiante_id, sala_id, politica_reserva_id, inicio, fin)
                values (:id, :codigo, :estudiante, :sala, :politica, '2030-01-02T15:00:00Z', '2030-01-02T16:00:00Z')
                """).param("id", reservaId).param("codigo", UUID.randomUUID()).param("estudiante", UUID.fromString(usuario.id()))
                .param("sala", UUID.fromString(sala.id())).param("politica", UUID.fromString(politica.id())).update();
        var incidencia = comprobarCrud(sesion, "incidencias-tecnicas", Map.of(
                "codigoCorrelacion", UUID.randomUUID().toString(), "reservaId", reservaId.toString(),
                "operacion", "confirmar", "codigoError", "ERROR_TEST"), "detalleSeguro", "Mensaje de prueba");

        mvc.perform(autenticado(delete(sala.ruta()), sesion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("REFERENCIA_INVALIDA"));

        mvc.perform(autenticado(delete(incidencia.ruta()), sesion)).andExpect(status().isNoContent());
        mvc.perform(autenticado(get(incidencia.ruta()), sesion)).andExpect(status().isNotFound());
        jdbc.sql("delete from reservas where id = :id").param("id", reservaId).update();
        for (var registro : List.of(politica, cierre, horario,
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
    void fichaDeSalaReflejaCambiosDelGestorYPermiteConsultarSalasDeshabilitadas() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var sala = crearGestion("/api/gestion/salas", Map.of(
                "codigo", "HU03", "nombre", "Sala de prueba HU-03", "ubicacion", "Piso 2", "capacidad", 4
        ), gestor);
        var salaId = sala.get("id").asText();
        var rutaFicha = "/api/salas/" + salaId;
        var equipo = crearGestion("/api/gestion/equipamientos", Map.of("nombre", "Pizarra HU-03"), gestor);
        var equipoId = equipo.get("id").asText();
        try {
            mvc.perform(get(rutaFicha)).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(get("/api/salas/" + UUID.randomUUID()), estudiante))
                    .andExpect(status().isNotFound());
            mvc.perform(autenticado(get(rutaFicha), estudiante))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.codigo").value("HU03"))
                    .andExpect(jsonPath("$.nombre").value("Sala de prueba HU-03"))
                    .andExpect(jsonPath("$.ubicacion").value("Piso 2"))
                    .andExpect(jsonPath("$.capacidad").value(4))
                    .andExpect(jsonPath("$.habilitada").value(true))
                    .andExpect(jsonPath("$.equipamiento").isEmpty());

            crearGestion("/api/gestion/salas-equipamientos", Map.of(
                    "salaId", salaId, "equipamientoId", equipoId, "cantidad", 1
            ), gestor);
            mvc.perform(autenticado(get(rutaFicha), estudiante))
                    .andExpect(jsonPath("$.equipamiento[0].nombre").value("Pizarra HU-03"))
                    .andExpect(jsonPath("$.equipamiento[0].cantidad").value(1));

            mvc.perform(autenticado(put("/api/gestion/salas/" + salaId)
                            .content(json.writeValueAsString(Map.of(
                                    "codigo", "HU03", "nombre", "Sala renovada HU-03", "ubicacion", "Biblioteca",
                                    "capacidad", 8, "habilitada", false
                            ))), gestor))
                    .andExpect(status().isOk());
            mvc.perform(autenticado(put("/api/gestion/equipamientos/" + equipoId)
                            .content(json.writeValueAsString(Map.of("nombre", "Pizarra móvil HU-03"))), gestor))
                    .andExpect(status().isOk());
            mvc.perform(autenticado(put("/api/gestion/salas-equipamientos/" + salaId + "/" + equipoId)
                            .content(json.writeValueAsString(Map.of("cantidad", 3))), gestor))
                    .andExpect(status().isOk());

            mvc.perform(autenticado(get(rutaFicha), estudiante))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Sala renovada HU-03"))
                    .andExpect(jsonPath("$.ubicacion").value("Biblioteca"))
                    .andExpect(jsonPath("$.capacidad").value(8))
                    .andExpect(jsonPath("$.habilitada").value(false))
                    .andExpect(jsonPath("$.equipamiento[0].nombre").value("Pizarra móvil HU-03"))
                    .andExpect(jsonPath("$.equipamiento[0].cantidad").value(3));
            UUID id = UUID.fromString(salaId);
            var catalogoHabilitado = mvc.perform(autenticado(get("/api/salas"), estudiante))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(json.readValue(catalogoHabilitado, SalaResponse[].class))
                    .extracting(SalaResponse::id).doesNotContain(id);
            var catalogoCompleto = mvc.perform(autenticado(
                            get("/api/salas").param("incluirDeshabilitadas", "true"), estudiante))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(json.readValue(catalogoCompleto, SalaResponse[].class))
                    .filteredOn(item -> item.id().equals(id))
                    .extracting(SalaResponse::habilitada).containsExactly(false);
        } finally {
            jdbc.sql("delete from salas_equipamientos where sala_id = :id")
                    .param("id", UUID.fromString(salaId)).update();
            jdbc.sql("delete from salas where id = :id").param("id", UUID.fromString(salaId)).update();
            jdbc.sql("delete from equipamientos where id = :id").param("id", UUID.fromString(equipoId)).update();
        }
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

    @Test
    void aplicaUnHorarioAVariasSalasSinDuplicadosNiCambiosParciales() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var zona = ZoneId.of("America/La_Paz");
        var fecha = LocalDate.now(zona).plusDays(1);
        var dia = fecha.getDayOfWeek().getValue();
        var ruta = "/api/gestion/horarios-sala";
        var primera = crearGestion("/api/gestion/salas", Map.of("codigo", "LOTE-A", "nombre", "Sala lote A",
                "ubicacion", "Piso 2", "capacidad", 6), gestor).get("id").asText();
        var segunda = crearGestion("/api/gestion/salas", Map.of("codigo", "LOTE-B", "nombre", "Sala lote B",
                "ubicacion", "Piso 2", "capacidad", 6), gestor).get("id").asText();
        try {
            crearGestion(ruta, Map.of("salaId", primera, "diaSemana", dia, "abre", "09:00", "cierra", "11:00"), gestor);
            crearGestion(ruta, Map.of("salaId", primera, "diaSemana", dia, "abre", "14:00", "cierra", "15:00"), gestor);
            var datos = new HashMap<String, Object>(Map.of("salaIds", List.of(primera, segunda, segunda), "diaSemana", dia,
                    "abre", "09:00", "cierra", "11:00"));
            var lote = ruta + "/lote";
            mvc.perform(autenticado(post(lote).content(json.writeValueAsString(datos)), estudiante))
                    .andExpect(status().isForbidden());
            datos.put("salaIds", List.of());
            mvc.perform(autenticado(post(lote).content(json.writeValueAsString(datos)), gestor))
                    .andExpect(status().isBadRequest());
            datos.put("salaIds", List.of(segunda, UUID.randomUUID().toString()));
            mvc.perform(autenticado(post(lote).content(json.writeValueAsString(datos)), gestor))
                    .andExpect(status().isNotFound());
            datos.put("salaIds", List.of(primera, segunda, segunda));
            datos.put("cierra", "08:00");
            mvc.perform(autenticado(post(lote).content(json.writeValueAsString(datos)), gestor))
                    .andExpect(status().is(422));
            mvc.perform(autenticado(get(ruta).param("salaId", segunda), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

            datos.put("cierra", "11:00");
            var cuerpo = json.writeValueAsString(datos);
            mvc.perform(autenticado(post(lote).content(cuerpo), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.creados").value(1)).andExpect(jsonPath("$.existentes").value(1));
            mvc.perform(autenticado(post(lote).content(cuerpo), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.creados").value(0)).andExpect(jsonPath("$.existentes").value(2));
            mvc.perform(autenticado(get(ruta).param("salaId", primera), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
            mvc.perform(autenticado(get(ruta).param("salaId", segunda), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
            for (var sala : List.of(primera, segunda)) {
                mvc.perform(autenticado(get("/api/salas/" + sala + "/disponibilidad")
                                .param("fecha", fecha.toString()).param("porBloques", "true"), estudiante))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.franjas[1].estado").value("LIBRE"))
                        .andExpect(jsonPath("$.franjas[1].inicio").value(fecha.atTime(9, 0).atZone(zona).toInstant().toString()));
            }
        } finally {
            limpiarSalaDeReservas(primera);
            limpiarSalaDeReservas(segunda);
        }
    }

    @Test
    void aplicaRangosInclusivosEnUnaOVariasSalasYValidaReservas() throws Exception {
        var ahora = Instant.parse("2030-01-30T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var primera = salaParaReservas(gestor, "RANGO-A");
        var segunda = salaParaReservas(gestor, "RANGO-B");
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        var ruta = "/api/gestion/horarios-sala";
        var inicio = LocalDate.parse("2030-01-31");
        var fin = LocalDate.parse("2030-02-02");
        var datos = Map.of("fechaInicio", inicio.toString(), "fechaFin", fin.toString(), "abre", "09:00", "cierra", "11:00");
        try {
            var individual = new HashMap<String, Object>(datos);
            individual.put("salaId", primera);
            var horario = crearGestion(ruta, individual, gestor);
            assertThat(horario.get("fechaInicio").asText()).isEqualTo(inicio.toString());
            assertThat(horario.get("fechaFin").asText()).isEqualTo(fin.toString());

            var lote = new HashMap<String, Object>(datos);
            lote.put("salaIds", List.of(primera, segunda));
            lote.put("fechaFin", inicio.minusDays(1).toString());
            mvc.perform(autenticado(post(ruta + "/lote").content(json.writeValueAsString(lote)), gestor))
                    .andExpect(status().is(422));
            lote.put("fechaFin", fin.toString());
            var cuerpo = json.writeValueAsString(lote);
            mvc.perform(autenticado(post(ruta + "/lote").content(cuerpo), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.creados").value(1)).andExpect(jsonPath("$.existentes").value(1));

            for (var sala : List.of(primera, segunda)) {
                var disponibilidad = "/api/salas/" + sala + "/disponibilidad";
                for (var dia : List.of(inicio, inicio.plusDays(1), fin)) {
                    assertThat(consultarFranjas(disponibilidad, dia, estudiante).franjas())
                            .anyMatch(franja -> franja.estado() == LIBRE && franja.inicio().equals(horaBoliviana(dia, 9, 0)));
                }
                assertThat(consultarFranjas(disponibilidad, fin.plusDays(1), estudiante).franjas())
                        .allMatch(franja -> franja.estado() == NO_HABILITADA);
            }

            individual.put("fechaFin", inicio.toString());
            mvc.perform(autenticado(put(ruta + "/" + horario.get("id").asText())
                            .content(json.writeValueAsString(individual)), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.fechaFin").value(inicio.toString()));
            confirmarSala(estudiante, segunda, fin + "T09:00:00-04:00", fin + "T10:00:00-04:00");
            mvc.perform(autenticado(post("/api/reservas").content(solicitudSala(primera,
                            fin + "T09:00:00-04:00", fin + "T10:00:00-04:00")), estudiante))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("SALA_NO_DISPONIBLE"));
        } finally {
            limpiarSalaDeReservas(primera);
            limpiarSalaDeReservas(segunda);
            limpiarPolitica(politica);
        }
    }

    @Test
    void aplicaUnCierreContinuoAVariasSalasSoloTrasAceptarTodasLasReservas() throws Exception {
        var ahora = Instant.parse("2030-01-30T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var otro = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var inicio = LocalDate.parse("2030-01-31");
        var medio = inicio.plusDays(1);
        var fin = inicio.plusDays(2);
        var primera = salaParaReservas(gestor, "CIERRE-A", inicio, medio, fin);
        var segunda = salaParaReservas(gestor, "CIERRE-B", inicio, medio, fin);
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        var ruta = "/api/gestion/cierres-sala";
        try {
            var uno = confirmarSala(estudiante, primera, medio + "T10:00:00-04:00", medio + "T11:00:00-04:00");
            var dos = confirmarSala(otro, segunda, medio + "T10:00:00-04:00", medio + "T11:00:00-04:00");
            var datos = json.writeValueAsString(Map.of("salaIds", List.of(primera, segunda, primera),
                    "inicio", inicio + "T12:00:00-04:00", "fin", fin + "T10:00:00-04:00", "motivo", "Mantenimiento"));

            mvc.perform(autenticado(post(ruta + "/lote").content(datos), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(post(ruta + "/lote").content(datos), gestor))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.reservasAfectadas.length()").value(2));
            mvc.perform(autenticado(post(ruta + "/lote").param("reservasAceptadas", uno.get("id").asText())
                            .content(datos), gestor)).andExpect(status().isConflict());
            for (var sala : List.of(primera, segunda)) {
                mvc.perform(autenticado(get(ruta).param("salaId", sala), gestor))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            }

            mvc.perform(autenticado(post(ruta + "/lote").param("reservasAceptadas", uno.get("id").asText(), dos.get("id").asText())
                            .content(datos), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.creados").value(2));
            mvc.perform(autenticado(post(ruta + "/lote").content(datos), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.creados").value(0)).andExpect(jsonPath("$.existentes").value(2));

            for (var sala : List.of(primera, segunda)) {
                var disponibilidad = "/api/salas/" + sala + "/disponibilidad";
                assertThat(consultarFranjas(disponibilidad, medio, estudiante).franjas())
                        .allMatch(franja -> franja.estado() == NO_HABILITADA);
                assertThat(consultarFranjas(disponibilidad, fin, estudiante).franjas())
                        .anyMatch(franja -> franja.estado() == LIBRE && franja.inicio().equals(horaBoliviana(fin, 10, 0)));
                assertThat(contarReservas(sala)).isEqualTo(1);
            }
        } finally {
            for (var sala : List.of(primera, segunda)) {
                jdbc.sql("delete from cierres_sala where sala_id = :id").param("id", UUID.fromString(sala)).update();
                limpiarSalaDeReservas(sala);
            }
            limpiarPolitica(politica);
        }
    }

    @Test
    void disponibilidadPorBloquesUsaHoraBolivianaYActualizaLosEstados() throws Exception {
        when(reloj.instant()).thenReturn(Instant.parse("2030-01-02T13:05:00Z"));
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var fecha = LocalDate.parse("2030-01-02");
        var sala = crearGestion("/api/gestion/salas", Map.of(
                "codigo", "HU04", "nombre", "Sala de prueba HU-04", "ubicacion", "Piso 2", "capacidad", 6
        ), gestor);
        var salaId = sala.get("id").asText();
        UUID id = UUID.fromString(salaId);
        UUID politicaId = UUID.randomUUID();
        jdbc.sql("""
                insert into politicas_reserva (id, vigente_desde, publicado_en, publicado_por)
                values (:id, '2029-12-15T00:00:00Z', '2029-12-15T00:00:00Z', :gestor)
                """).param("id", politicaId).param("gestor", UUID.fromString(gestor.id())).update();
        try {
            var horario = crearGestion("/api/gestion/horarios-sala", Map.of(
                    "salaId", salaId, "diaSemana", fecha.getDayOfWeek().getValue(), "abre", "09:00", "cierra", "13:00"
            ), gestor);
            confirmarSala(estudiante, salaId, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            jdbc.sql("""
                    insert into reservas (id, codigo_constancia, estudiante_id, sala_id, politica_reserva_id,
                        inicio, fin, estado, cancelada_en)
                    values (:reserva, :codigo, :estudiante, :sala, :politica,
                        '2030-01-02T13:30:00Z', '2030-01-02T14:00:00Z', 'cancelada', now())
                    """).param("reserva", UUID.randomUUID()).param("codigo", UUID.randomUUID())
                    .param("estudiante", UUID.fromString(estudiante.id())).param("sala", id)
                    .param("politica", politicaId).update();
            var cierre = crearGestion("/api/gestion/cierres-sala", Map.of(
                    "salaId", salaId, "inicio", fecha + "T11:00:00-04:00",
                    "fin", fecha + "T12:20:00-04:00", "motivo", "Cierre de prueba"
            ), gestor);

            var ruta = "/api/salas/" + salaId + "/disponibilidad";
            var bloques = consultarFranjas(ruta, fecha, estudiante);
            assertThat(bloques.salaId()).isEqualTo(id);
            assertThat(bloques.fecha()).isEqualTo(fecha);
            assertThat(bloques.franjas()).containsExactly(
                    new Franja(horaBoliviana(fecha, 0, 0), horaBoliviana(fecha, 9, 30), NO_HABILITADA),
                    new Franja(horaBoliviana(fecha, 9, 30), horaBoliviana(fecha, 10, 0), LIBRE),
                    new Franja(horaBoliviana(fecha, 10, 0), horaBoliviana(fecha, 11, 0), OCUPADA),
                    new Franja(horaBoliviana(fecha, 11, 0), horaBoliviana(fecha, 12, 20), NO_HABILITADA),
                    new Franja(horaBoliviana(fecha, 12, 20), horaBoliviana(fecha, 12, 50), LIBRE),
                    new Franja(horaBoliviana(fecha, 12, 50), horaBoliviana(fecha.plusDays(1), 0, 0), NO_HABILITADA)
            );

            mvc.perform(autenticado(get(ruta).param("fecha", fecha.minusDays(1).toString())
                            .param("porBloques", "true"), estudiante))
                    .andExpect(status().is(422))
                    .andExpect(jsonPath("$.codigo").value("FECHA_NO_PERMITIDA"));
            mvc.perform(autenticado(get(ruta).param("fecha", "2030-02-30").param("porBloques", "true"), estudiante))
                    .andExpect(status().isBadRequest());
            mvc.perform(autenticado(post("/api/reservas").content(
                            solicitudSala(salaId, fecha + "T09:00:00-04:00", fecha + "T09:30:00-04:00")), estudiante))
                    .andExpect(status().is(422))
                    .andExpect(jsonPath("$.codigo").value("FECHA_NO_PERMITIDA"));

            mvc.perform(autenticado(put("/api/gestion/horarios-sala/" + horario.get("id").asText())
                            .content(json.writeValueAsString(Map.of(
                                    "salaId", salaId, "diaSemana", fecha.getDayOfWeek().getValue(),
                                    "abre", "09:00", "cierra", "12:30"
                            ))), gestor))
                    .andExpect(status().isOk());
            assertThat(consultarFranjas(ruta, fecha, estudiante).franjas())
                    .filteredOn(franja -> franja.estado() == LIBRE)
                    .extracting(Franja::inicio).containsExactly(horaBoliviana(fecha, 9, 30));

            mvc.perform(autenticado(delete("/api/gestion/cierres-sala/" + cierre.get("id").asText()), gestor))
                    .andExpect(status().isNoContent());
            assertThat(consultarFranjas(ruta, fecha, estudiante).franjas())
                    .filteredOn(franja -> franja.estado() == LIBRE)
                    .extracting(Franja::inicio).containsExactly(
                            horaBoliviana(fecha, 9, 30), horaBoliviana(fecha, 11, 0),
                            horaBoliviana(fecha, 11, 30), horaBoliviana(fecha, 12, 0));
        } finally {
            jdbc.sql("delete from reservas where sala_id = :id").param("id", id).update();
            jdbc.sql("delete from cierres_sala where sala_id = :id").param("id", id).update();
            jdbc.sql("delete from horarios_sala where sala_id = :id").param("id", id).update();
            jdbc.sql("delete from salas where id = :id").param("id", id).update();
            jdbc.sql("delete from politicas_reserva where id = :id").param("id", politicaId).update();
        }
    }

    private DisponibilidadSalaResponse consultarFranjas(String ruta, LocalDate fecha, SesionPrueba estudiante)
            throws Exception {
        var contenido = mvc.perform(autenticado(get(ruta).param("fecha", fecha.toString())
                        .param("porBloques", "true"), estudiante))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readValue(contenido, DisponibilidadSalaResponse.class);
    }

    private Instant horaBoliviana(LocalDate fecha, int hora, int minuto) {
        return fecha.atTime(hora, minuto).atZone(ZoneId.of("America/La_Paz")).toInstant();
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
    void consultaConstanciaPersistidaYSoloMuestraReservasPropias() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var titular = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var otro = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var ahora = Instant.parse("2030-01-05T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var fecha = LocalDate.parse("2030-01-06");
        var sala = salaParaReservas(gestor, "HU06-CONSULTA", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        try {
            var confirmada = confirmarSala(titular, sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            var reservaId = UUID.fromString(confirmada.get("id").asText());
            var otraReserva = confirmarSala(otro, sala, fecha + "T11:00:00-04:00", fecha + "T12:00:00-04:00");
            var ruta = "/api/reservas/" + reservaId + "/constancia";
            var fila = jdbc.sql("""
                    select reserva.id, reserva.codigo_constancia, reserva.sala_id, sala.nombre,
                        reserva.inicio, reserva.fin, reserva.estado, politica.plazo_cancelacion_min, politica.plazo_modificacion_min
                    from reservas reserva join salas sala on sala.id = reserva.sala_id
                    join politicas_reserva politica on politica.id = reserva.politica_reserva_id
                    where reserva.id = :id
                    """).param("id", reservaId).query((rs, numero) -> new ConstanciaReservaResponse(
                    rs.getObject("id", UUID.class), rs.getObject("codigo_constancia", UUID.class),
                    rs.getObject("sala_id", UUID.class), rs.getString("nombre"),
                    rs.getObject("inicio", OffsetDateTime.class).toInstant(),
                    rs.getObject("fin", OffsetDateTime.class).toInstant(),
                    EstadoReserva.valueOf(rs.getString("estado")), rs.getObject("plazo_cancelacion_min", Integer.class),
                    rs.getObject("plazo_modificacion_min", Integer.class))).single();
            assertThat(fila.codigoConstancia().toString()).isEqualTo(confirmada.get("codigoConstancia").asText());
            assertThat(fila.estado()).isEqualTo(EstadoReserva.confirmada);

            var segundaSesion = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
            for (var sesion : List.of(titular, segundaSesion)) {
                var respuesta = mvc.perform(autenticado(get(ruta), sesion))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
                assertThat(json.readValue(respuesta, ConstanciaReservaResponse.class)).isEqualTo(fila);
            }
            mvc.perform(autenticado(get("/api/reservas"), titular))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(reservaId.toString()));
            mvc.perform(autenticado(get("/api/reservas"), otro))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(otraReserva.get("id").asText()));
            mvc.perform(autenticado(get(ruta), otro))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"))
                    .andExpect(jsonPath("$.codigoConstancia").doesNotExist());
            mvc.perform(autenticado(get("/api/reservas/" + UUID.randomUUID() + "/constancia"), otro))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
            mvc.perform(get(ruta)).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/reservas")).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(get("/api/reservas"), gestor)).andExpect(status().isForbidden());

            var titularId = UUID.fromString(titular.id());
            jdbc.sql("update perfiles_estudiante set habilitacion = 'no_habilitado' where usuario_id = :id")
                    .param("id", titularId).update();
            try {
                mvc.perform(autenticado(get(ruta), titular)).andExpect(status().isOk());
                jdbc.sql("update usuarios_universitarios set activo = false where id = :id").param("id", titularId).update();
                mvc.perform(autenticado(get(ruta), titular)).andExpect(status().isForbidden());
            } finally {
                jdbc.sql("update usuarios_universitarios set activo = true where id = :id").param("id", titularId).update();
                jdbc.sql("update perfiles_estudiante set habilitacion = 'habilitado' where usuario_id = :id")
                        .param("id", titularId).update();
            }
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(politica);
        }
    }

    @Test
    void cancelaEnElLimiteLiberaLaFranjaYRegistraUnSoloEvento() throws Exception {
        var fecha = LocalDate.parse("2030-02-11");
        var ahora = horaBoliviana(fecha, 8, 0);
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var otro = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var sala = salaParaReservas(gestor, "HU09-CANCELAR", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of("plazoCancelacionMin", 30));
        try {
            var vencida = confirmarSala(estudiante, sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            var reserva = confirmarSala(estudiante, sala, fecha + "T12:00:00-04:00", fecha + "T13:00:00-04:00");
            var id = reserva.get("id").asText();
            var ruta = "/api/reservas/" + id + "/cancelacion";
            mvc.perform(post(ruta)).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(post(ruta), otro)).andExpect(status().isNotFound());
            var limite = horaBoliviana(fecha, 11, 30);
            when(reloj.instant()).thenReturn(limite);
            mvc.perform(autenticado(post("/api/reservas/" + vencida.get("id").asText() + "/cancelacion"), estudiante))
                    .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value("PLAZO_CANCELACION_VENCIDO"));
            mvc.perform(autenticado(post(ruta), estudiante)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.canceladaEn").value(limite.toString()));
            mvc.perform(autenticado(post(ruta), estudiante)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("RESERVA_CANCELADA"));
            mvc.perform(autenticado(patch("/api/reservas/" + id).content(solicitudSala(sala,
                            fecha + "T14:00:00-04:00", fecha + "T15:00:00-04:00")), estudiante))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("RESERVA_CANCELADA"));
            mvc.perform(autenticado(get("/api/reservas/" + id + "/constancia"), estudiante))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("cancelada"))
                    .andExpect(jsonPath("$.codigoConstancia").value(reserva.get("codigoConstancia").asText()));
            confirmarSala(otro, sala, fecha + "T12:00:00-04:00", fecha + "T13:00:00-04:00");
            assertThat(jdbc.sql("""
                    select accion::text || ':' || (antes->>'estado') || ':' || (despues->>'estado')
                    from historial_reserva where reserva_id = :id and actor_id = :actor
                    """).param("id", UUID.fromString(id)).param("actor", UUID.fromString(estudiante.id())).query(String.class).list())
                    .containsExactly("cancelacion:confirmada:cancelada");
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(politica);
        }
    }

    @Test
    void ampliaUnaReservaSinDuplicarlaYUsaLasDosVersionesDePolitica() throws Exception {
        var fecha = LocalDate.parse("2030-02-12");
        var ahora = horaBoliviana(fecha, 7, 0);
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var otro = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var sala = salaParaReservas(gestor, "HU09-MODIFICAR", fecha);
        var anterior = politicaParaReservas(gestor, ahora, Map.of("plazoModificacionMin", 30));
        var vigente = politicaParaReservas(gestor, ahora.plusSeconds(1), Map.of("duracionMaxMin", 120,
                "maxReservasSimultaneas", 1, "maxReservasPorPeriodo", 1, "periodo", "dia", "plazoModificacionMin", 240));
        try {
            var reserva = confirmarSala(estudiante, sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            confirmarSala(otro, sala, fecha + "T12:00:00-04:00", fecha + "T13:00:00-04:00");
            when(reloj.instant()).thenReturn(horaBoliviana(fecha, 8, 0));
            var id = reserva.get("id").asText();
            var ruta = "/api/reservas/" + id;
            var extension = solicitudSala(sala, fecha + "T10:00:00-04:00", fecha + "T12:00:00-04:00");
            mvc.perform(patch(ruta)).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(patch(ruta).content(extension), otro)).andExpect(status().isNotFound());
            mvc.perform(autenticado(get(ruta + "/disponibilidad").param("salaId", sala).param("fecha", fecha.toString()), otro))
                    .andExpect(status().isNotFound());
            var disponibilidad = mvc.perform(autenticado(get(ruta + "/disponibilidad").param("salaId", sala)
                            .param("fecha", fecha.toString()), estudiante)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(json.readValue(disponibilidad, DisponibilidadSalaResponse.class).franjas())
                    .anyMatch(franja -> franja.estado() == LIBRE && franja.inicio().equals(horaBoliviana(fecha, 10, 0)));
            mvc.perform(autenticado(patch(ruta).content(solicitudSala(sala,
                            fecha + "T11:00:00-04:00", fecha + "T13:00:00-04:00")), estudiante))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("RESERVA_SOLAPADA"));
            mvc.perform(autenticado(patch(ruta).content(solicitudSala(sala,
                            fecha + "T14:00:00-04:00", fecha + "T17:00:00-04:00")), estudiante))
                    .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value("DURACION_MAXIMA_EXCEDIDA"));
            doAnswer(invocacion -> {
                invocacion.callRealMethod();
                throw new DataIntegrityViolationException("Fallo simulado al registrar el cambio");
            }).doCallRealMethod().when(historialPersistido).crear(any());
            mvc.perform(autenticado(patch(ruta).content(extension), estudiante)).andExpect(status().isConflict());
            mvc.perform(autenticado(get(ruta + "/constancia"), estudiante)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.fin").value(horaBoliviana(fecha, 11, 0).toString()));
            mvc.perform(autenticado(patch(ruta).content(extension), estudiante)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.politicaReservaId").value(vigente));
            when(reloj.instant()).thenReturn(horaBoliviana(fecha, 9, 0));
            mvc.perform(autenticado(patch(ruta).content(solicitudSala(sala,
                            fecha + "T15:00:00-04:00", fecha + "T16:00:00-04:00")), estudiante))
                    .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value("PLAZO_MODIFICACION_VENCIDO"));
            mvc.perform(autenticado(get(ruta + "/constancia"), estudiante)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.fin").value(horaBoliviana(fecha, 12, 0).toString()))
                    .andExpect(jsonPath("$.codigoConstancia").value(reserva.get("codigoConstancia").asText()));
            assertThat(contarReservas(sala)).isEqualTo(2);
            assertThat(jdbc.sql("""
                    select (antes->>'politicaReservaId') || ':' || (despues->>'politicaReservaId')
                    from historial_reserva where reserva_id = :id and accion = 'modificacion' and actor_id = :actor
                    """).param("id", UUID.fromString(id)).param("actor", UUID.fromString(estudiante.id())).query(String.class).list())
                    .containsExactly(anterior + ":" + vigente);
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(vigente);
            limpiarPolitica(anterior);
        }
    }

    @Test
    void gestorFiltraEIntervieneConMotivoActorDeSesionYBitacora() throws Exception {
        var fecha = LocalDate.parse("2030-02-13");
        var siguiente = fecha.plusDays(1);
        var ahora = horaBoliviana(fecha, 8, 0);
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var otro = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var sala = salaParaReservas(gestor, "HU10-ORIGEN", fecha);
        var destino = salaParaReservas(gestor, "HU10-DESTINO", siguiente);
        var politica = politicaParaReservas(gestor, ahora, Map.of("plazoModificacionMin", 240, "plazoCancelacionMin", 240));
        var ruta = "/api/gestion/reservas";
        try {
            var reserva = confirmarSala(estudiante, sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            confirmarSala(otro, destino, siguiente + "T10:00:00-04:00", siguiente + "T11:00:00-04:00");
            var detalle = ruta + "/" + reserva.get("id").asText();
            var bitacora = detalle + "/historial";
            var cancelacion = detalle + "/cancelacion";
            var nuevo = new HashMap<>(Map.of("salaId", destino, "inicio", siguiente + "T10:30:00-04:00",
                    "fin", siguiente + "T11:30:00-04:00"));

            mvc.perform(get(ruta)).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(get(ruta), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(get(detalle), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(get(bitacora), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(get(ruta), gestor)).andExpect(status().isOk());
            mvc.perform(autenticado(get(ruta).param("salaId", sala).param("fecha", fecha.toString())
                            .param("estado", "confirmada"), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].codigoEstudiante").value("DEMO-E01"));
            mvc.perform(autenticado(get(ruta).param("salaId", sala).param("fecha", siguiente.toString()), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            mvc.perform(autenticado(patch(detalle).content(json.writeValueAsString(nuevo)), gestor)).andExpect(status().isBadRequest());
            mvc.perform(autenticado(post(cancelacion).content("{\"motivo\":\"   \"}"), gestor)).andExpect(status().isBadRequest());
            nuevo.put("motivo", "Corrección por mantenimiento");
            mvc.perform(autenticado(patch(detalle).content(json.writeValueAsString(nuevo)), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(post(cancelacion).content("{\"motivo\":\"Prueba\"}"), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(patch(detalle).content(json.writeValueAsString(nuevo)), gestor)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("RESERVA_SOLAPADA"));
            mvc.perform(autenticado(get(bitacora), gestor)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

            nuevo.put("inicio", siguiente + "T11:00:00-04:00");
            nuevo.put("fin", siguiente + "T12:00:00-04:00");
            var cierre = crearGestion("/api/gestion/cierres-sala", Map.of("salaId", destino,
                    "inicio", nuevo.get("inicio"), "fin", nuevo.get("fin"), "motivo", "Mantenimiento"), gestor);
            mvc.perform(autenticado(patch(detalle).content(json.writeValueAsString(nuevo)), gestor))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("SALA_NO_DISPONIBLE"));
            mvc.perform(autenticado(delete("/api/gestion/cierres-sala/" + cierre.get("id").asText()), gestor))
                    .andExpect(status().isNoContent());
            doAnswer(invocacion -> {
                invocacion.callRealMethod();
                throw new DataIntegrityViolationException("Fallo simulado al registrar la intervención");
            }).doCallRealMethod().when(historialPersistido).crear(any());
            mvc.perform(autenticado(patch(detalle).content(json.writeValueAsString(nuevo)), gestor)).andExpect(status().isConflict());
            mvc.perform(autenticado(get(detalle), gestor)).andExpect(status().isOk()).andExpect(jsonPath("$.salaId").value(sala));
            mvc.perform(autenticado(get(bitacora), gestor)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

            nuevo.put("actorId", otro.id());
            mvc.perform(autenticado(patch(detalle).content(json.writeValueAsString(nuevo)), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.codigoConstancia").value(reserva.get("codigoConstancia").asText()));
            var historial = mvc.perform(autenticado(get(bitacora), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].accion").value("modificacion"))
                    .andExpect(jsonPath("$[0].actorId").value(gestor.id())).andExpect(jsonPath("$[0].codigoActor").value("DEMO-G01"))
                    .andExpect(jsonPath("$[0].fecha").isNotEmpty()).andExpect(jsonPath("$[0].motivo").value("Corrección por mantenimiento"))
                    .andExpect(jsonPath("$[0].antes.salaId").value(sala)).andExpect(jsonPath("$[0].despues.salaId").value(destino))
                    .andReturn().getResponse().getContentAsString();
            var evento = "/api/gestion/historial-reserva/" + json.readTree(historial).get(0).get("id").asText();
            mvc.perform(autenticado(delete(evento), gestor)).andExpect(status().isMethodNotAllowed());
            mvc.perform(autenticado(put(detalle).content(json.writeValueAsString(nuevo)), gestor)).andExpect(status().isMethodNotAllowed());
            mvc.perform(autenticado(delete(detalle), gestor)).andExpect(status().isMethodNotAllowed());

            mvc.perform(autenticado(post(cancelacion).content("{\"motivo\":\"  Solicitud del estudiante  \"}"), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("cancelada"));
            mvc.perform(autenticado(get(ruta).param("salaId", destino).param("fecha", siguiente.toString())
                            .param("estado", "cancelada"), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].canceladaEn").value(ahora.toString()));
            mvc.perform(autenticado(get(bitacora), gestor)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].motivo").value("Solicitud del estudiante"))
                    .andExpect(jsonPath("$[0].antes.estado").value("confirmada")).andExpect(jsonPath("$[0].despues.estado").value("cancelada"));
            assertThat(contarReservas(sala)).isZero();
            assertThat(contarReservas(destino)).isEqualTo(1);
        } finally {
            jdbc.sql("delete from cierres_sala where sala_id = :id").param("id", UUID.fromString(destino)).update();
            limpiarSalaDeReservas(sala);
            limpiarSalaDeReservas(destino);
            limpiarPolitica(politica);
        }
    }

    @Test
    void reporteCuadraPorSalaYEstadoConLimitesInclusivosEnBolivia() throws Exception {
        var desde = LocalDate.parse("2030-02-14");
        var hasta = desde.plusDays(1);
        var fuera = hasta.plusDays(1);
        var ahora = horaBoliviana(desde.minusDays(2), 8, 0);
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var otro = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var primera = salaParaReservas(gestor, "HU11-A", desde, hasta);
        var segunda = salaParaReservas(gestor, "HU11-B", desde.minusDays(1), desde);
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        var ruta = "/api/gestion/reportes/reservas";
        try {
            var horarios = "/api/gestion/horarios-sala";
            crearGestion(horarios, Map.of("salaId", primera, "fechaInicio", desde.toString(), "fechaFin", desde.toString(),
                    "abre", "00:00", "cierra", "02:00"), gestor);
            crearGestion(horarios, Map.of("salaId", segunda, "fechaInicio", hasta.toString(), "fechaFin", hasta.toString(),
                    "abre", "22:00", "cierra", "23:59"), gestor);
            crearGestion(horarios, Map.of("salaId", segunda, "fechaInicio", fuera.toString(), "fechaFin", fuera.toString(),
                    "abre", "00:00", "cierra", "02:00"), gestor);
            confirmarSala(estudiante, primera, desde + "T00:00:00-04:00", desde + "T01:00:00-04:00");
            var cancelada = confirmarSala(estudiante, primera, desde + "T09:00:00-04:00", desde + "T10:00:00-04:00");
            var movida = confirmarSala(otro, segunda, desde + "T10:00:00-04:00", desde + "T11:00:00-04:00");
            confirmarSala(otro, segunda, hasta + "T23:00:00-04:00", hasta + "T23:45:00-04:00");
            confirmarSala(otro, segunda, fuera + "T00:00:00-04:00", fuera + "T01:00:00-04:00");
            confirmarSala(otro, segunda, desde.minusDays(1) + "T10:00:00-04:00", desde.minusDays(1) + "T11:00:00-04:00");

            mvc.perform(get(ruta).param("desde", desde.toString()).param("hasta", hasta.toString()))
                    .andExpect(status().isUnauthorized());
            mvc.perform(autenticado(get(ruta).param("desde", desde.toString()).param("hasta", hasta.toString()), estudiante))
                    .andExpect(status().isForbidden());
            mvc.perform(autenticado(get(ruta).param("desde", desde.toString()).param("hasta", hasta.toString()), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(4))
                    .andExpect(jsonPath("$.confirmadas").value(4)).andExpect(jsonPath("$.canceladas").value(0));

            mvc.perform(autenticado(post("/api/reservas/" + cancelada.get("id").asText() + "/cancelacion"), estudiante))
                    .andExpect(status().isOk());
            mvc.perform(autenticado(patch("/api/gestion/reservas/" + movida.get("id").asText())
                    .content(json.writeValueAsString(Map.of("salaId", primera, "inicio", hasta + "T12:00:00-04:00",
                            "fin", hasta + "T13:00:00-04:00", "motivo", "Cambio de sala"))), gestor))
                    .andExpect(status().isOk());

            mvc.perform(autenticado(get(ruta).param("desde", desde.toString()).param("hasta", hasta.toString()), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(4))
                    .andExpect(jsonPath("$.confirmadas").value(3)).andExpect(jsonPath("$.canceladas").value(1))
                    .andExpect(jsonPath("$.porSala[0].salaId").value(primera))
                    .andExpect(jsonPath("$.porSala[0].total").value(3))
                    .andExpect(jsonPath("$.porSala[1].salaId").value(segunda))
                    .andExpect(jsonPath("$.porSala[1].total").value(1));
            mvc.perform(autenticado(get(ruta).param("desde", desde.toString()).param("hasta", desde.toString())
                            .param("salaId", primera), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.salaId").value(primera)).andExpect(jsonPath("$.porSala.length()").value(1))
                    .andExpect(jsonPath("$.confirmadas").value(1)).andExpect(jsonPath("$.canceladas").value(1));
            mvc.perform(autenticado(get(ruta).param("desde", hasta.toString()).param("hasta", hasta.toString())
                            .param("salaId", segunda), gestor)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
            mvc.perform(autenticado(get(ruta).param("desde", fuera.plusDays(1).toString()).param("hasta", fuera.plusDays(1).toString()), gestor))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.confirmadas").value(0))
                    .andExpect(jsonPath("$.canceladas").value(0)).andExpect(jsonPath("$.porSala").isEmpty());
            mvc.perform(autenticado(get(ruta).param("desde", hasta.toString()).param("hasta", desde.toString()), gestor))
                    .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value("PERIODO_INVALIDO"));
            mvc.perform(autenticado(get(ruta).param("desde", desde.toString()), gestor)).andExpect(status().isBadRequest());
            mvc.perform(autenticado(get(ruta).param("desde", desde.toString()).param("hasta", hasta.toString())
                            .param("salaId", UUID.randomUUID().toString()), gestor)).andExpect(status().isNotFound());
        } finally {
            limpiarSalaDeReservas(primera);
            limpiarSalaDeReservas(segunda);
            limpiarPolitica(politica);
        }
    }

    @Test
    void revisaIncidenciasAnonimasYAplicaSuspensionesReversiblesSoloComoGestor() throws Exception {
        var fecha = LocalDate.parse("2030-03-01");
        var ahora = horaBoliviana(fecha, 8, 0);
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var titular = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var observador = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var sala = salaParaReservas(gestor, "INC-A", fecha);
        var otraSala = salaParaReservas(gestor, "INC-B", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        var gestion = "/api/gestion/incidencias-sala";
        var reporte = "/api/salas/" + sala + "/incidencias";
        var desuso = "{\"tipo\":\"desuso\",\"detalle\":\"La sala estaba vacía\"}";
        var revision = "{\"confirmar\":true,\"motivo\":\"Verificado por el gestor\"}";
        try {
            var reserva = confirmarSala(titular, sala, fecha + "T10:00:00-04:00", fecha + "T13:00:00-04:00");
            when(reloj.instant()).thenReturn(horaBoliviana(fecha, 10, 0));
            mvc.perform(post(reporte).content(desuso)).andExpect(status().isUnauthorized());
            mvc.perform(autenticado(post(reporte).content(desuso), gestor)).andExpect(status().isForbidden());
            mvc.perform(autenticado(post("/api/salas/" + otraSala + "/incidencias").content(desuso), observador))
                    .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value("SALA_SIN_RESERVA_VIGENTE"));
            mvc.perform(autenticado(get(gestion), observador)).andExpect(status().isForbidden());
            var id = registrarIncidencia(reporte, desuso, observador);
            var contenido = mvc.perform(autenticado(get(gestion).param("estado", "pendiente"), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(id)).andExpect(jsonPath("$[0].reservaId").value(reserva.get("id").asText()))
                    .andExpect(jsonPath("$[0].codigoTitular").value("DEMO-E01"))
                    .andReturn().getResponse().getContentAsString();
            assertThat(contenido).doesNotContain("DEMO-E02", observador.id(), "reportante", "denunciante");

            var caso = gestion + "/" + id;
            var fin = horaBoliviana(fecha, 11, 0);
            var sancion = json.writeValueAsString(Map.of("motivo", "Incidencia verificada", "fin", fin.toString()));
            mvc.perform(autenticado(post(caso + "/suspension").content(sancion), gestor)).andExpect(status().isConflict());
            mvc.perform(autenticado(patch(caso).content(revision), observador)).andExpect(status().isForbidden());
            mvc.perform(autenticado(patch(caso).content(revision), gestor)).andExpect(status().isNoContent());
            mvc.perform(autenticado(patch(caso).content(revision), gestor)).andExpect(status().isConflict());
            mvc.perform(autenticado(post(caso + "/suspension").content(sancion), observador)).andExpect(status().isForbidden());
            mvc.perform(autenticado(post(caso + "/suspension").content(sancion), gestor)).andExpect(status().isCreated())
                    .andExpect(jsonPath("$.aplicadaPor").value(gestor.id())).andExpect(jsonPath("$.estudianteId").value(titular.id()));
            mvc.perform(autenticado(post(caso + "/suspension").content(sancion), gestor)).andExpect(status().isConflict());
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puedeReservar").value(false)).andExpect(jsonPath("$.suspendidoHasta").value(fin.toString()));
            mvc.perform(autenticado(post("/api/reservas").content(solicitudSala(otraSala,
                            fecha + "T14:00:00-04:00", fecha + "T15:00:00-04:00")), titular))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.codigo").value("ESTUDIANTE_SUSPENDIDO"));
            assertThat(contarReservas(sala)).isEqualTo(1);

            var segundoCaso = gestion + "/" + registrarIncidencia(reporte,
                    "{\"tipo\":\"mal_uso\"}", observador);
            when(reloj.instant()).thenReturn(fin);
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puedeReservar").value(true));
            mvc.perform(autenticado(patch(segundoCaso).content(revision), gestor)).andExpect(status().isNoContent());
            var respuesta = mvc.perform(autenticado(post(segundoCaso + "/suspension").content(json.writeValueAsString(
                            Map.of("motivo", "Segundo caso verificado", "fin", horaBoliviana(fecha, 12, 0).toString()))), gestor))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            var suspensionId = json.readTree(respuesta).get("id").asText();
            mvc.perform(autenticado(post("/api/gestion/suspensiones-estudiante/" + suspensionId + "/levantamiento")
                            .content("{\"motivo\":\"Corrección de la revisión\"}"), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.levantadaPor").value(gestor.id()));
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puedeReservar").value(true));
            confirmarSala(titular, otraSala, fecha + "T14:00:00-04:00", fecha + "T15:00:00-04:00");
        } finally {
            for (var id : List.of(sala, otraSala)) {
                jdbc.sql("delete from incidencias_sala where sala_id = :id").param("id", UUID.fromString(id)).update();
                limpiarSalaDeReservas(id);
            }
            jdbc.sql("delete from suspensiones_estudiante where estudiante_id = :id")
                    .param("id", UUID.fromString(titular.id())).update();
            limpiarPolitica(politica);
        }
    }

    @Test
    void programaSuspensionesSinSolapamientoYRespetaLosLimitesDeVigencia() throws Exception {
        var fecha = LocalDate.parse("2030-03-04");
        var ahora = horaBoliviana(fecha, 8, 0);
        when(reloj.instant()).thenReturn(ahora);
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var titular = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var observador = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var sala = salaParaReservas(gestor, "HU13-A", fecha);
        var otraSala = salaParaReservas(gestor, "HU13-B", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        var gestion = "/api/gestion/incidencias-sala/";
        var reporte = "/api/salas/" + sala + "/incidencias";
        var sanciones = "/api/gestion/suspensiones-estudiante/";
        var titularId = UUID.fromString(titular.id());
        try {
            confirmarSala(titular, sala, fecha + "T10:00:00-04:00", fecha + "T13:00:00-04:00");
            var registrada = horaBoliviana(fecha, 10, 0);
            when(reloj.instant()).thenReturn(registrada);
            var primero = gestion + registrarIncidencia(reporte, "{\"tipo\":\"desuso\"}", observador);
            var segundo = gestion + registrarIncidencia(reporte, "{\"tipo\":\"mal_uso\"}", observador);
            for (var caso : List.of(primero, segundo)) {
                mvc.perform(autenticado(patch(caso).content("{\"confirmar\":true,\"motivo\":\"Incidencia verificada\"}"), gestor))
                        .andExpect(status().isNoContent());
            }

            var inicio = horaBoliviana(fecha, 10, 30);
            var fin = horaBoliviana(fecha, 11, 0);
            mvc.perform(autenticado(post(primero + "/suspension")
                            .content(solicitudSuspension(registrada.minusSeconds(1), fin)), gestor))
                    .andExpect(status().is(422));
            mvc.perform(autenticado(post(primero + "/suspension")
                            .content(solicitudSuspension(inicio, inicio)), gestor))
                    .andExpect(status().is(422));
            var primeraRespuesta = mvc.perform(autenticado(post(primero + "/suspension")
                            .content(solicitudSuspension(inicio, fin)), gestor)).andExpect(status().isCreated())
                    .andExpect(jsonPath("$.registradaEn").value(registrada.toString()))
                    .andExpect(jsonPath("$.inicio").value(inicio.toString())).andExpect(jsonPath("$.fin").value(fin.toString()))
                    .andExpect(jsonPath("$.aplicadaPor").value(gestor.id()))
                    .andReturn().getResponse().getContentAsString();
            var primera = sanciones + json.readTree(primeraRespuesta).get("id").asText();

            mvc.perform(autenticado(post(segundo + "/suspension")
                            .content(solicitudSuspension(fin.minusSeconds(1), fin.plusSeconds(900))), gestor))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("SUSPENSION_SOLAPADA"));
            var segundaRespuesta = mvc.perform(autenticado(post(segundo + "/suspension")
                            .content(solicitudSuspension(fin, fin.plusSeconds(900))), gestor)).andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            var segunda = sanciones + json.readTree(segundaRespuesta).get("id").asText();
            var levantar = "{\"motivo\":\"Corrección de la programación\"}";
            mvc.perform(autenticado(post(segunda + "/levantamiento").content(levantar), observador))
                    .andExpect(status().isForbidden());
            mvc.perform(autenticado(post(segunda + "/levantamiento").content(levantar), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.levantadaEn").value(registrada.toString()))
                    .andExpect(jsonPath("$.levantadaPor").value(gestor.id()));

            when(reloj.instant()).thenReturn(inicio.minusSeconds(1));
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puedeReservar").value(true))
                    .andExpect(jsonPath("$.proximaSuspensionEn").value(inicio.toString()));
            confirmarSala(titular, otraSala, fecha + "T14:00:00-04:00", fecha + "T15:00:00-04:00");

            when(reloj.instant()).thenReturn(inicio);
            var solicitud = solicitudSala(otraSala, fecha + "T15:00:00-04:00", fecha + "T16:00:00-04:00");
            mvc.perform(autenticado(post("/api/reservas").content(solicitud), titular)).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codigo").value("ESTUDIANTE_SUSPENDIDO"));
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.suspendidoHasta").value(fin.toString()));

            when(reloj.instant()).thenReturn(fin);
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puedeReservar").value(true)).andExpect(jsonPath("$.proximaSuspensionEn").isEmpty());
            mvc.perform(autenticado(post(primera + "/levantamiento").content(levantar), gestor)).andExpect(status().isConflict());
            confirmarSala(titular, otraSala, fecha + "T15:00:00-04:00", fecha + "T16:00:00-04:00");

            jdbc.sql("update perfiles_estudiante set habilitacion = 'no_habilitado' where usuario_id = :id").param("id", titularId).update();
            mvc.perform(autenticado(get("/api/auth/me"), titular)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.puedeReservar").value(false));
        } finally {
            jdbc.sql("update perfiles_estudiante set habilitacion = 'habilitado' where usuario_id = :id").param("id", titularId).update();
            jdbc.sql("delete from incidencias_sala where sala_id = :id").param("id", UUID.fromString(sala)).update();
            jdbc.sql("delete from suspensiones_estudiante where estudiante_id = :id").param("id", titularId).update();
            limpiarSalaDeReservas(sala);
            limpiarSalaDeReservas(otraSala);
            limpiarPolitica(politica);
        }
    }

    private String solicitudSuspension(Instant inicio, Instant fin) {
        return json.writeValueAsString(Map.of("motivo", "Medida verificada", "inicio", inicio.toString(), "fin", fin.toString()));
    }

    private String registrarIncidencia(String ruta, String datos, SesionPrueba estudiante) throws Exception {
        var cuerpo = mvc.perform(autenticado(post(ruta).content(datos), estudiante)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asText();
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void unGuardadoRevertidoNoEmiteConstanciaYDejaUnaIncidenciaDepurada(CapturedOutput salida) throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var titular = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var ahora = Instant.parse("2030-01-05T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var fecha = LocalDate.parse("2030-01-06");
        var sala = salaParaReservas(gestor, "HU06-REVERSION", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of());
        var detalleSensible = "contraseña-ficticia-HU07, token-ficticio-HU07, correo-ficticio-HU07";
        try {
            doAnswer(invocacion -> {
                invocacion.callRealMethod();
                throw new DataIntegrityViolationException(detalleSensible);
            }).when(reservasPersistidas).crear(any(Reserva.class));

            var respuesta = mvc.perform(autenticado(post("/api/reservas")
                            .content(solicitudSala(sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00")), titular))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.codigo").value("GUARDADO_RESERVA_FALLIDO"))
                    .andExpect(jsonPath("$.codigoConstancia").doesNotExist())
                    .andReturn().getResponse().getContentAsString();
            var correlacion = UUID.fromString(json.readTree(respuesta).get("codigoCorrelacion").asText());
            assertThat(contarReservas(sala)).isZero();
            mvc.perform(autenticado(get("/api/reservas"), titular))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            var incidencia = jdbc.sql("""
                    select reserva_id, operacion, codigo_error, detalle_seguro from incidencias_tecnicas
                    where codigo_correlacion = :codigo
                    """).param("codigo", correlacion).query().singleRow();
            assertThat(incidencia).containsEntry("reserva_id", null)
                    .containsEntry("operacion", "CONFIRMAR_RESERVA")
                    .containsEntry("codigo_error", "GUARDADO_RESERVA_FALLIDO")
                    .containsEntry("detalle_seguro", "tipo=DataIntegrityViolationException");
            assertThat(salida.getAll()).contains("codigoCorrelacion=" + correlacion)
                    .doesNotContain("contraseña-ficticia-HU07", "token-ficticio-HU07", "correo-ficticio-HU07");
            assertThat(respuesta).doesNotContain(detalleSensible, titular.id(), sala);
            jdbc.sql("delete from incidencias_tecnicas where codigo_correlacion = :codigo").param("codigo", correlacion).update();
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(politica);
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void conservaLaReferenciaEnLogsCuandoLaIncidenciaNoPuedePersistirse(CapturedOutput salida) throws Exception {
        var titular = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        doThrow(new DataAccessResourceFailureException("secreto-ficticio-conexion-HU07"))
                .when(incidenciasPersistidas).crear(any(IncidenciaTecnica.class));
        doThrow(new DataAccessResourceFailureException("secreto-ficticio-solicitud-HU07"))
                .when(reservasPersistidas).buscarConfirmadasSolapadas(any(), any(), any(), any());
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var fecha = LocalDate.now(ZoneId.of("America/La_Paz")).plusDays(1);
        var sala = salaParaReservas(gestor, "HU07-LOG", fecha);
        try {
            var respuesta = mvc.perform(autenticado(post("/api/reservas")
                            .content(solicitudSala(sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00")), titular))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.codigo").value("GUARDADO_RESERVA_FALLIDO"))
                    .andReturn().getResponse().getContentAsString();
            var correlacion = UUID.fromString(json.readTree(respuesta).get("codigoCorrelacion").asText());
            assertThat(salida.getAll()).contains("codigoCorrelacion=" + correlacion + " operacion=CONFIRMAR_RESERVA",
                            "codigoCorrelacion=" + correlacion + " operacion=REGISTRAR_INCIDENCIA codigoError=INCIDENCIA_NO_PERSISTIDA")
                    .doesNotContain("secreto-ficticio-conexion-HU07", "secreto-ficticio-solicitud-HU07");
            assertThat(respuesta).doesNotContain("secreto-ficticio");
            assertThat(contarReservas(sala)).isZero();
        } finally {
            limpiarSalaDeReservas(sala);
        }
    }

    @Test
    void sondaDeSaludCompruebaLaBaseSinExponerDetalles() throws Exception {
        mvc.perform(get("/api/salud")).andExpect(status().isNoContent());
        doThrow(new DataAccessResourceFailureException("detalle-interno-HU07")).when(jdbc).sql("select 1");
        var cuerpo = mvc.perform(get("/api/salud")).andExpect(status().isServiceUnavailable())
                .andReturn().getResponse().getContentAsString();
        assertThat(cuerpo).isEmpty();
    }

    @Test
    void confirmaUnaSolaReservaConcurrenteYPermiteLaFranjaContigua() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var primero = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var segundo = iniciarSesion("DEMO-E02", "clave-estudiante-alternativa");
        var ahora = Instant.parse("2030-01-05T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var fecha = LocalDate.parse("2030-01-06");
        var sala = salaParaReservas(gestor, "HU05-CONC", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of("duracionMaxMin", 60));
        try {
            var solicitud = solicitudSala(sala, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00");
            var respuestas = confirmarEnParalelo(primero, solicitud, segundo, solicitud);
            assertThat(respuestas).extracting(MockHttpServletResponse::getStatus).containsExactlyInAnyOrder(201, 409);
            var rechazo = respuestas.stream().filter(respuesta -> respuesta.getStatus() == 409).findFirst().orElseThrow();
            assertThat(json.readTree(rechazo.getContentAsString()).get("codigo").asText()).isEqualTo("RESERVA_SOLAPADA");
            assertThat(contarReservas(sala)).isEqualTo(1);

            var respuesta = mvc.perform(autenticado(get("/api/salas/" + sala + "/disponibilidad")
                            .param("fecha", fecha.toString()).param("porBloques", "true"), segundo))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            var disponibilidad = json.readValue(respuesta, DisponibilidadSalaResponse.class);
            assertThat(disponibilidad.franjas()).contains(new Franja(
                    Instant.parse("2030-01-06T14:00:00Z"), Instant.parse("2030-01-06T15:00:00Z"), OCUPADA));
            confirmarSala(segundo, sala, fecha + "T11:00:00-04:00", fecha + "T12:00:00-04:00");
            assertThat(contarReservas(sala)).isEqualTo(2);
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(politica);
        }
    }

    @Test
    void aplicaDuracionAnticipacionYCupoDeLaVersionVigente() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var ahora = Instant.parse("2030-01-05T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var hoy = LocalDate.parse("2030-01-05");
        var maniana = hoy.plusDays(1);
        var sala = salaParaReservas(gestor, "HU05-LIM", hoy, maniana);
        var politica = politicaParaReservas(gestor, ahora, Map.of(
                "duracionMaxMin", 60, "anticipacionMinimaMin", 30, "anticipacionMaximaMin", 1440,
                "maxReservasPorPeriodo", 1, "periodo", "dia"));
        var nuevaVersion = politicaParaReservas(gestor, ahora.plusSeconds(60), Map.of("duracionMaxMin", 30));
        try {
            comprobarLimite(estudiante, sala, hoy + "T09:00:00-04:00", hoy + "T10:01:00-04:00",
                    "DURACION_MAXIMA_EXCEDIDA");
            comprobarLimite(estudiante, sala, hoy + "T08:29:00-04:00", hoy + "T09:00:00-04:00",
                    "ANTICIPACION_MINIMA_NO_CUMPLIDA");
            comprobarLimite(estudiante, sala, maniana + "T08:01:00-04:00", maniana + "T09:00:00-04:00",
                    "ANTICIPACION_MAXIMA_EXCEDIDA");
            assertThat(contarReservas(sala)).isZero();

            var primera = confirmarSala(estudiante, sala, hoy + "T08:30:00-04:00", hoy + "T09:30:00-04:00");
            assertThat(primera.get("politicaReservaId").asText()).isEqualTo(politica);
            comprobarLimite(estudiante, sala, hoy + "T09:30:00-04:00", hoy + "T10:30:00-04:00",
                    "CUPO_PERIODO_AGOTADO");
            confirmarSala(estudiante, sala, maniana + "T08:00:00-04:00", maniana + "T09:00:00-04:00");

            when(reloj.instant()).thenReturn(ahora.plusSeconds(60));
            comprobarLimite(estudiante, sala, hoy + "T10:00:00-04:00", hoy + "T11:00:00-04:00",
                    "DURACION_MAXIMA_EXCEDIDA");
            var ultima = confirmarSala(estudiante, sala, hoy + "T10:00:00-04:00", hoy + "T10:30:00-04:00");
            assertThat(ultima.get("politicaReservaId").asText()).isEqualTo(nuevaVersion);
            mvc.perform(autenticado(get("/api/gestion/reservas/" + primera.get("id").asText()), gestor))
                    .andExpect(jsonPath("$.politicaReservaId").value(politica));
            assertThat(contarReservas(sala)).isEqualTo(3);
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(politica);
            limpiarPolitica(nuevaVersion);
        }
    }

    @Test
    void admiteCuatroHorasConSetentaYDosHorasDeAnticipacionYRechazaCadaExceso() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var ahora = Instant.parse("2030-01-05T14:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var fecha = LocalDate.parse("2030-01-08");
        var sala = salaParaReservas(gestor, "HU08-UMBRAL", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of(
                "duracionMaxMin", 240, "anticipacionMaximaMin", 4320, "maxReservasPorPeriodo", 1, "periodo", "dia"));
        try {
            comprobarLimite(estudiante, sala, fecha + "T09:00:00-04:00", fecha + "T13:01:00-04:00",
                    "DURACION_MAXIMA_EXCEDIDA");
            comprobarLimite(estudiante, sala, fecha + "T10:00:01-04:00", fecha + "T11:00:01-04:00",
                    "ANTICIPACION_MAXIMA_EXCEDIDA");
            assertThat(contarReservas(sala)).isZero();
            mvc.perform(autenticado(get("/api/salas/" + sala + "/disponibilidad")
                            .param("porBloques", "true").param("fecha", fecha.toString()), estudiante))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.duracionMaximaMin").value(240));

            var confirmada = confirmarSala(estudiante, sala, fecha + "T10:00:00-04:00", fecha + "T14:00:00-04:00");
            assertThat(confirmada.get("politicaReservaId").asText()).isEqualTo(politica);
            assertThat(confirmada.get("inicio").asText()).isEqualTo(ahora.plus(72, ChronoUnit.HOURS).toString());
            assertThat(confirmada.get("fin").asText()).isEqualTo(ahora.plus(76, ChronoUnit.HOURS).toString());

            when(reloj.instant()).thenReturn(ahora.plus(4, ChronoUnit.HOURS));
            comprobarLimite(estudiante, sala, fecha + "T14:00:00-04:00", fecha + "T15:00:00-04:00",
                    "CUPO_PERIODO_AGOTADO");
            assertThat(contarReservas(sala)).isEqualTo(1);
        } finally {
            limpiarSalaDeReservas(sala);
            limpiarPolitica(politica);
        }
    }

    @Test
    void versionaPoliticasConPermisosAtribucionYValidacionDeReglas() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var estudiante = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var ahora = Instant.parse("2030-01-05T14:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var ruta = "/api/gestion/politicas";
        var falsaAtribucion = json.writeValueAsString(Map.of("activarAhora", true, "duracionMaxMin", 240,
                "publicadoPor", estudiante.id()));
        mvc.perform(autenticado(post(ruta).content(falsaAtribucion), estudiante)).andExpect(status().isForbidden());
        mvc.perform(autenticado(get(ruta), estudiante)).andExpect(status().isForbidden());
        for (var datos : List.of(
                Map.of("vigenteDesde", ahora.minusSeconds(1).toString()),
                Map.of("activarAhora", true, "anticipacionMinimaMin", 60, "anticipacionMaximaMin", 59),
                Map.of("activarAhora", true, "maxReservasPorPeriodo", 1),
                Map.of("activarAhora", true, "periodo", "dia"),
                Map.of("activarAhora", true, "vigenteDesde", ahora.plusSeconds(1).toString()),
                Map.of("duracionMaxMin", 240))) {
            mvc.perform(autenticado(post(ruta).content(json.writeValueAsString(datos)), gestor))
                    .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value("POLITICA_INVALIDA"));
        }
        mvc.perform(autenticado(post(ruta).content("{\"activarAhora\":true,\"duracionMaxMin\":0}"), gestor))
                .andExpect(status().isBadRequest());

        var creada = mvc.perform(autenticado(post(ruta).content(falsaAtribucion), gestor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicadoPor").value(gestor.id()))
                .andExpect(jsonPath("$.vigenteDesde").value(ahora.toString()))
                .andReturn().getResponse().getContentAsString();
        var primera = json.readTree(creada).get("id").asText();
        var inicioProgramado = ahora.plusSeconds(60);
        var siguiente = politicaParaReservas(gestor, inicioProgramado, Map.of("duracionMaxMin", 20));
        var rutaPrimera = ruta + "/" + primera;
        var datosProgramados = json.writeValueAsString(Map.of("vigenteDesde", inicioProgramado.toString(), "duracionMaxMin", 20));
        try {
            mvc.perform(autenticado(get(ruta), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.vigenteId").value(primera))
                    .andExpect(jsonPath("$.versiones[0].id").value(siguiente));
            mvc.perform(autenticado(put(rutaPrimera).content(datosProgramados), gestor))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("POLITICA_PROTEGIDA"));
            mvc.perform(autenticado(delete(rutaPrimera), gestor))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("POLITICA_PROTEGIDA"));
            mvc.perform(autenticado(put(rutaPrimera).content(datosProgramados), estudiante)).andExpect(status().isForbidden());
            mvc.perform(autenticado(delete(rutaPrimera), estudiante)).andExpect(status().isForbidden());

            when(reloj.instant()).thenReturn(inicioProgramado);
            mvc.perform(autenticado(get(ruta), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.vigenteId").value(siguiente));
            mvc.perform(autenticado(get(rutaPrimera), gestor)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.duracionMaxMin").value(240));

            var fecha = LocalDate.parse("2030-01-06");
            var sala = salaParaReservas(gestor, "HU08-BLOQUE", fecha);
            try {
                mvc.perform(autenticado(get("/api/salas/" + sala + "/disponibilidad")
                                .param("porBloques", "true").param("fecha", fecha.toString()), estudiante))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.duracionMaximaMin").value(20))
                        .andExpect(jsonPath("$.franjas[1].inicio").value("2030-01-06T12:00:00Z"))
                        .andExpect(jsonPath("$.franjas[1].fin").value("2030-01-06T12:20:00Z"))
                        .andExpect(jsonPath("$.franjas[1].estado").value("LIBRE"));
            } finally {
                limpiarSalaDeReservas(sala);
            }
        } finally {
            limpiarPolitica(primera);
            limpiarPolitica(siguiente);
        }
    }

    @Test
    void serializaElCupoDelMismoEstudianteAunqueLasSalasSeanDistintas() throws Exception {
        var gestor = iniciarSesion("DEMO-G01", "clave-gestor-prueba");
        var sesionUno = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var sesionDos = iniciarSesion("DEMO-E01", "clave-estudiante-prueba");
        var ahora = Instant.parse("2030-01-05T12:00:00Z");
        when(reloj.instant()).thenReturn(ahora);
        var fecha = LocalDate.parse("2030-01-06");
        var salaUno = salaParaReservas(gestor, "HU05-CUPO-A", fecha);
        var salaDos = salaParaReservas(gestor, "HU05-CUPO-B", fecha);
        var politica = politicaParaReservas(gestor, ahora, Map.of("maxReservasSimultaneas", 1));
        try {
            var respuestas = confirmarEnParalelo(
                    sesionUno, solicitudSala(salaUno, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00"),
                    sesionDos, solicitudSala(salaDos, fecha + "T10:00:00-04:00", fecha + "T11:00:00-04:00"));
            assertThat(respuestas).extracting(MockHttpServletResponse::getStatus).containsExactlyInAnyOrder(201, 422);
            var rechazo = respuestas.stream().filter(respuesta -> respuesta.getStatus() == 422).findFirst().orElseThrow();
            assertThat(json.readTree(rechazo.getContentAsString()).get("codigo").asText()).isEqualTo("CUPO_SIMULTANEO_AGOTADO");
            assertThat(contarReservas(salaUno) + contarReservas(salaDos)).isEqualTo(1);
        } finally {
            limpiarSalaDeReservas(salaUno);
            limpiarSalaDeReservas(salaDos);
            limpiarPolitica(politica);
        }
    }

    private List<MockHttpServletResponse> confirmarEnParalelo(
            SesionPrueba sesionUno, String solicitudUno, SesionPrueba sesionDos, String solicitudDos
    ) throws Exception {
        var barrera = new CyclicBarrier(2);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var primera = ejecutor.submit(() -> {
                barrera.await(5, TimeUnit.SECONDS);
                return mvc.perform(autenticado(post("/api/reservas").content(solicitudUno), sesionUno))
                        .andReturn().getResponse();
            });
            var segunda = ejecutor.submit(() -> {
                barrera.await(5, TimeUnit.SECONDS);
                return mvc.perform(autenticado(post("/api/reservas").content(solicitudDos), sesionDos))
                        .andReturn().getResponse();
            });
            return List.of(primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS));
        }
    }

    private String salaParaReservas(SesionPrueba gestor, String codigo, LocalDate... fechas) throws Exception {
        var salaId = crearGestion("/api/gestion/salas", Map.of("codigo", codigo, "nombre", "Sala de prueba " + codigo,
                "ubicacion", "Piso 2", "capacidad", 6), gestor).get("id").asText();
        for (var fecha : fechas) {
            crearGestion("/api/gestion/horarios-sala", Map.of("salaId", salaId,
                    "diaSemana", fecha.getDayOfWeek().getValue(), "abre", "08:00", "cierra", "17:00"), gestor);
        }
        return salaId;
    }

    private String politicaParaReservas(SesionPrueba gestor, Instant vigencia, Map<String, Object> limites) throws Exception {
        var datos = new HashMap<>(limites);
        datos.put("vigenteDesde", vigencia.toString());
        datos.put("publicadoPor", gestor.id());
        return crearGestion("/api/gestion/politicas", datos, gestor).get("id").asText();
    }

    private void comprobarLimite(SesionPrueba estudiante, String sala, String inicio, String fin, String codigo) throws Exception {
        mvc.perform(autenticado(post("/api/reservas").content(solicitudSala(sala, inicio, fin)), estudiante))
                .andExpect(status().is(422)).andExpect(jsonPath("$.codigo").value(codigo));
    }

    private long contarReservas(String salaId) {
        return jdbc.sql("select count(*) from reservas where sala_id = :id and estado = 'confirmada'")
                .param("id", UUID.fromString(salaId)).query(Long.class).single();
    }

    private void limpiarSalaDeReservas(String salaId) {
        var id = UUID.fromString(salaId);
        jdbc.sql("delete from historial_reserva where reserva_id in (select id from reservas where sala_id = :id)")
                .param("id", id).update();
        jdbc.sql("delete from reservas where sala_id = :id").param("id", id).update();
        jdbc.sql("delete from horarios_sala where sala_id = :id").param("id", id).update();
        jdbc.sql("delete from salas where id = :id").param("id", id).update();
    }

    private void limpiarPolitica(String politicaId) {
        jdbc.sql("delete from politicas_reserva where id = :id").param("id", UUID.fromString(politicaId)).update();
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
