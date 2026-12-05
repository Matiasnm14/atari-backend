# Atari UPB

Backend del sistema de reservas de salas de estudio. El proyecto usa Java 21, Spring Boot y PostgreSQL.

## Desarrollo local

Con Java 21 y Docker Compose, ejecuta estos comandos desde la raíz del proyecto.

```bash
docker compose up -d --wait db
./mvnw verify
java -jar atari-api/target/atari-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

- [Swagger UI](http://localhost:8080/swagger-ui.html) muestra los endpoints de Atari a medida que se implementan.
- [OpenAPI JSON](http://localhost:8080/v3/api-docs) publica el contrato que genera Springdoc.
- PostgreSQL escucha en `127.0.0.1:5433`. Si ese puerto está ocupado, exporta `ATARI_DB_PORT` antes de levantar Compose y ejecutar la API.
- La prueba de arranque usa su propio PostgreSQL con Testcontainers. `./mvnw verify` requiere acceso a Docker y puede ejecutarse por separado del servicio de Compose.

## Base de datos y documentación

Flyway aplica los scripts de [data/src/main/resources/db/migration](data/src/main/resources/db/migration) al arrancar. Agrega un nuevo archivo `V<n>__<descripcion>.sql` para cada cambio al esquema. Hibernate valida los mapeos existentes. El usuario de migración necesita poder habilitar `btree_gist`, o la extensión debe estar instalada previamente en la base de datos.

El perfil `dev` trae la conexión local de Compose. Para usar otra base de datos, proporciona `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y `SPRING_DATASOURCE_PASSWORD`. Swagger se habilita en los perfiles `dev` y `demo`. Si se presenta la demo a través de un proxy, enruta también `/swagger-ui.html`, `/swagger-ui/` y `/v3/api-docs` y sus subrutas hacia la API.

## CRUD de gestión

En los perfiles `dev` y `demo`, define `SPRING_SECURITY_USER_PASSWORD` antes de arrancar la API. En Swagger, usa **Authorize** con el usuario `gestor` y esa contraseña. Puedes cambiar el usuario con `SPRING_SECURITY_USER_NAME`. Para peticiones de escritura desde otro cliente, obtén la cookie `XSRF-TOKEN` con `GET /v3/api-docs` y envíala junto con la cabecera `X-XSRF-TOKEN` del mismo valor.

Los doce recursos están bajo `/api/gestion`. Cada uno permite crear con `POST`, consultar un registro con `GET`, reemplazar sus campos editables con `PUT` y eliminarlo con `DELETE`. Un `POST` exitoso devuelve la URL del nuevo registro en `Location`.

| Recursos | Forma de consultar, actualizar y eliminar |
| --- | --- |
| `usuarios-universitarios`, `salas`, `equipamientos`, `horarios-sala`, `cierres-sala`, `politicas`, `reservas`, `historial-reserva`, `incidencias-tecnicas`, `suspensiones-estudiante` | `/api/gestion/{recurso}/{id}` |
| `perfiles-estudiante` | `/api/gestion/perfiles-estudiante/{usuarioId}` |
| `salas-equipamientos` | `/api/gestion/salas-equipamientos/{salaId}/{equipamientoId}` |

Las claves, las fechas de registro y los códigos de constancia se asignan según el esquema. El `PUT` conserva los identificadores y esos valores generados. PostgreSQL protege las relaciones entre registros y las reservas solapadas. El CRUD corresponde a la gestión técnica en desarrollo y demo. Las reglas de cupo, elegibilidad, autorización institucional y auditoría del flujo de reservas corresponden a sus historias de usuario.
