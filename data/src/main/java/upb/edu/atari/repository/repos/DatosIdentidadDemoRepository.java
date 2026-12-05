package upb.edu.atari.repository.repos;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@Profile({"demo", "test"})
public class DatosIdentidadDemoRepository {
    private final JdbcClient jdbc;

    public DatosIdentidadDemoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void cargar(Map<String, String> hashes) {
        actualizarNombreAnterior("DEMO-E01", "Estudiante de demostración 1", "Estudiante de demo La Paz");
        actualizarNombreAnterior("DEMO-E02", "Estudiante de demostración 2", "Estudiante de demo Santa Cruz");
        actualizarNombreAnterior("DEMO-E03", "Estudiante de demostración 3", "Estudiante de demo adicional")
                .ifPresent(id -> jdbc.sql("""
                        update perfiles_estudiante set habilitacion = 'habilitado', verificado_en = now()
                        where usuario_id = :id and habilitacion = 'no_habilitado'
                        """).param("id", id).update());

        registrar("DEMO-G01", "Gestor de demostración", true, hashes.get("DEMO-G01"));
        registrar("DEMO-E01", "Estudiante de demo La Paz", false, hashes.get("DEMO-E01"));
        registrar("DEMO-E02", "Estudiante de demo Santa Cruz", false, hashes.get("DEMO-E02"));
        registrar("DEMO-E03", "Estudiante de demo adicional", false, hashes.get("DEMO-E03"));
    }

    public Optional<Credencial> buscarCredencialActiva(String codigo) {
        return jdbc.sql("""
                select usuario.id, credencial.hash_contrasena
                from usuarios_universitarios usuario
                join credenciales_demo credencial on credencial.usuario_id = usuario.id
                where usuario.codigo_universitario = :codigo and usuario.activo
                """)
                .param("codigo", codigo)
                .query((rs, row) -> new Credencial(rs.getObject("id", UUID.class), rs.getString("hash_contrasena")))
                .optional();
    }

    private void registrar(String codigo, String nombre, boolean gestor, String hash) {
        var creado = jdbc.sql("""
                insert into usuarios_universitarios (id, codigo_universitario, nombre_completo, es_gestor)
                values (:id, :codigo, :nombre, :gestor)
                on conflict (codigo_universitario) do nothing
                returning id
                """)
                .param("id", UUID.randomUUID())
                .param("codigo", codigo)
                .param("nombre", nombre)
                .param("gestor", gestor)
                .query(UUID.class)
                .optional();

        if (!gestor && creado.isPresent()) {
            jdbc.sql("""
                    insert into perfiles_estudiante (usuario_id, habilitacion, verificado_en)
                    values (:id, 'habilitado', now())
                    """)
                    .param("id", creado.get())
                    .update();
        }
        if (hash != null) {
            var id = creado.orElseGet(() -> jdbc.sql("""
                    select id from usuarios_universitarios where codigo_universitario = :codigo
                    """).param("codigo", codigo).query(UUID.class).single());
            jdbc.sql("""
                    insert into credenciales_demo (usuario_id, hash_contrasena) values (:id, :hash)
                    on conflict (usuario_id) do update set hash_contrasena = excluded.hash_contrasena
                    """)
                    .param("id", id)
                    .param("hash", hash)
                    .update();
        }
    }

    private Optional<UUID> actualizarNombreAnterior(String codigo, String nombreAnterior, String nombre) {
        return jdbc.sql("""
                update usuarios_universitarios set nombre_completo = :nombre
                where codigo_universitario = :codigo and nombre_completo = :anterior
                returning id
                """)
                .param("codigo", codigo)
                .param("anterior", nombreAnterior)
                .param("nombre", nombre)
                .query(UUID.class)
                .optional();
    }

    public record Credencial(UUID usuarioId, String hash) {
    }
}
