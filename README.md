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

## Identificación y habilitación

HU-01 y RF-01 usan cuentas ficticias únicamente en `demo` y `test`. Activa `dev,demo` para usar la base de datos local de Compose y probar por HTTP. Antes del primer arranque, exporta una contraseña distinta para cada cuenta que quieras usar. El arranque genera hashes PBKDF2 y los guarda en PostgreSQL. Puedes omitir la variable en reinicios posteriores para conservar el hash guardado.

| Código | Perfil inicial | Variable de contraseña |
| --- | --- | --- |
| `DEMO-G01` | Gestor | `ATARI_DEMO_G01_CLAVE` |
| `DEMO-E01` | Estudiante habilitado de La Paz | `ATARI_DEMO_E01_CLAVE` |
| `DEMO-E02` | Estudiante habilitado de Santa Cruz | `ATARI_DEMO_E02_CLAVE` |
| `DEMO-E03` | Estudiante habilitado adicional | `ATARI_DEMO_E03_CLAVE` |

1. Ejecuta `GET /api/auth/csrf` para recibir la cookie `XSRF-TOKEN`.
2. Ejecuta `POST /api/auth/login` con `codigoUniversitario` y `credencial`. Envía la cookie CSRF y la cabecera `X-XSRF-TOKEN` con el mismo valor. Swagger añade la cabecera al probar la API en el mismo origen.
3. Conserva la cookie de sesión `JSESSIONID` y pide un nuevo token con `GET /api/auth/csrf` después de iniciar sesión. `GET /api/auth/me` informa el permiso de gestor, el estado de habilitación y si la cuenta puede reservar.
4. Ejecuta `POST /api/auth/logout` con la sesión y el token CSRF vigente para cerrar la sesión.

Para probar ambas cuentas abre dos sesiones de navegador, inicia sesión como `DEMO-E01` y `DEMO-E02`, y verifica `puedeReservar: true` en `GET /api/auth/me`. El nombre de cada cuenta ficticia identifica la sede. El modelo de usuarios carece de un campo de sede y la validación usa la cuenta activa y el perfil estudiantil habilitado.

Para probar la confirmación, asigna un horario semanal a una sala habilitada y publica una política que entre en vigor en el entorno de demo con la sesión de `DEMO-G01`. Luego usa `POST /api/reservas` con `salaId`, `inicio` y `fin` en dos franjas distintas dentro de ese horario. La API toma el estudiante de la sesión y selecciona la política vigente.

El perfil `demo` por sí solo usa cookies seguras y se sirve por HTTPS. Un código desconocido, una contraseña incorrecta o una confirmación sin sesión devuelve `401`. Una sesión sin perfil estudiantil habilitado, con cuenta inactiva o sin permiso de gestor recibe `403` en la operación correspondiente. Una fuente de identidad indisponible devuelve `503`. La integración con la fuente institucional depende de la autorización de la UPB.

## Panel de salas de la demo

HU-02 y RF-09 precargan ocho salas de estudio (A–H) en **Piso 2** y cuatro salas de lectura (A–D) en **Biblioteca** con los perfiles `demo` y `test`. Los códigos `P2-A` y `BIB-A` distinguen las salas con la misma letra. La capacidad inicial de seis personas es un dato de demo editable. Los horarios y equipos se cargan desde el panel.

Con la API arrancada en el puerto 8080 con `--spring.profiles.active=dev,demo`, inicia el panel con Node.js 22.12 o superior.

```bash
cd frontend
npm ci
npm run dev
```

Abre [el panel local](http://localhost:5173) e inicia sesión con `DEMO-G01`. Si la API usa otro puerto, define `ATARI_API_URL` para iniciar Vite. Desde el panel puedes mantener las salas, asignar equipos, editar el horario semanal, registrar cierres y consultar la disponibilidad por fecha. Las fechas y horas del panel se interpretan en hora de Bolivia.

Cuando una deshabilitación, una reducción de horario o un cierre afecta reservas confirmadas, la API devuelve `409 RESERVAS_AFECTADAS` con las franjas afectadas. El primer intento deja el catálogo intacto. En el panel, **Aplicar y conservar reservas** envía los identificadores revisados. Si aparece otra reserva afectada entre intentos, el panel presenta la advertencia actualizada. La confirmación de reservas comprueba el horario y los cierres al guardar.

## CRUD de gestión

Usa una sesión de `DEMO-G01` para operar el CRUD de la demo. La API comprueba en la base de datos que la cuenta sigue activa y conserva el permiso de gestor.

Los doce recursos están bajo `/api/gestion`. Cada uno permite crear con `POST`, consultar un registro con `GET`, reemplazar sus campos editables con `PUT` y eliminarlo con `DELETE`. Un `POST` exitoso devuelve la URL del nuevo registro en `Location`.

| Recursos | Forma de consultar, actualizar y eliminar |
| --- | --- |
| `usuarios-universitarios`, `salas`, `equipamientos`, `horarios-sala`, `cierres-sala`, `politicas`, `reservas`, `historial-reserva`, `incidencias-tecnicas`, `suspensiones-estudiante` | `/api/gestion/{recurso}/{id}` |
| `perfiles-estudiante` | `/api/gestion/perfiles-estudiante/{usuarioId}` |
| `salas-equipamientos` | `/api/gestion/salas-equipamientos/{salaId}/{equipamientoId}` |

Las claves, las fechas de registro y los códigos de constancia se asignan según el esquema. El `PUT` conserva los identificadores y esos valores generados. PostgreSQL protege las relaciones entre registros y las reservas solapadas. Antes de guardar una reserva confirmada, la API comprueba que el estudiante está activo y habilitado. Las reglas de cupo, autorización institucional y auditoría corresponden a sus historias de usuario.
