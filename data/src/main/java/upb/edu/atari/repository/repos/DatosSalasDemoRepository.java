package upb.edu.atari.repository.repos;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Repository
@Profile({"demo", "test"})
public class DatosSalasDemoRepository {
    private final JdbcClient jdbc;

    public DatosSalasDemoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void cargar() {
        cargarGrupo("P2", "Sala de estudio", "Piso 2", 'H');
        cargarGrupo("BIB", "Sala de lectura", "Biblioteca", 'D');
    }

    private void cargarGrupo(String prefijo, String nombre, String ubicacion, char ultimaSala) {
        for (char letra = 'A'; letra <= ultimaSala; letra++) {
            String codigo = prefijo + "-" + letra;
            UUID id = UUID.nameUUIDFromBytes(("atari-demo-sala-" + codigo).getBytes(StandardCharsets.UTF_8));
            jdbc.sql("""
                    insert into salas (id, codigo, nombre, ubicacion, capacidad)
                    values (:id, :codigo, :nombre, :ubicacion, 6)
                    on conflict do nothing
                    """)
                    .param("id", id)
                    .param("codigo", codigo)
                    .param("nombre", nombre + " " + letra)
                    .param("ubicacion", ubicacion)
                    .update();
        }
    }
}
