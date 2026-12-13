# Atari UPB

Backend del sistema de reservas de salas de estudio. El proyecto usa Java 21, Spring Boot y PostgreSQL.

## Desarrollo local

Con Java 21 y Docker Compose, ejecuta estos comandos desde la raíz del proyecto.

```bash
docker compose up -d --wait db
./mvnw verify
java -jar atari-api/target/atari-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev,demo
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

Para probar la confirmación, asigna un horario a una sala habilitada y publica una política que entre en vigor en el entorno de demo con la sesión de `DEMO-G01`. Luego usa `POST /api/reservas` con `salaId`, `inicio` y `fin` en dos franjas distintas dentro de ese horario. La API toma el estudiante de la sesión y selecciona la política vigente.

El perfil `demo` por sí solo usa cookies seguras y se sirve por HTTPS. Un código desconocido, una contraseña incorrecta o una confirmación sin sesión devuelve `401`. Una sesión sin perfil estudiantil habilitado, con cuenta inactiva o sin permiso de gestor recibe `403` en la operación correspondiente. Una fuente de identidad indisponible devuelve `503`. La integración con la fuente institucional depende de la autorización de la UPB.

## Panel de salas de la demo

HU-02 y RF-09 precargan ocho salas de estudio (A–H) en **Piso 2** y cuatro salas de lectura (A–D) en **Biblioteca** con los perfiles `demo` y `test`. Los códigos `P2-A` y `BIB-A` distinguen las salas con la misma letra. La capacidad inicial de seis personas es un dato de demo editable. Los horarios y equipos se cargan desde el panel.

Con la API arrancada en el puerto 8080 con `--spring.profiles.active=dev,demo`, inicia el panel con Node.js 22.12 o superior.

```bash
cd frontend
npm ci
npm run dev
```

Abre [el panel local](http://localhost:5173) e inicia sesión con `DEMO-G01`. Si la API usa otro puerto, define `ATARI_API_URL` para iniciar Vite. Desde el panel puedes mantener las salas, asignar equipos, editar horarios, registrar cierres y consultar la disponibilidad por fecha. En **Políticas** puedes consultar las versiones publicadas y activar o programar una versión nueva. Las fechas y horas del panel se interpretan en hora de Bolivia.

Cuando una deshabilitación, una reducción de horario o un cierre afecta reservas confirmadas, la API devuelve `409 RESERVAS_AFECTADAS` con las franjas afectadas. El primer intento deja el catálogo intacto. En el panel, **Aplicar y conservar reservas** envía los identificadores revisados. Si aparece otra reserva afectada entre intentos, el panel presenta la advertencia actualizada. La confirmación de reservas comprueba el horario y los cierres al guardar.

En **Gestión → Horarios**, elige una sala o pulsa **Aplicar a varias salas** y marca las que quieras. En el calendario, selecciona el primer y el último día. Las horas de apertura y cierre se aplican a todos los días del rango, incluidos ambos extremos. Usa **Solo este día** para una fecha puntual o cambia **Vigencia** a **Semanal** para repetir el horario cada semana. El guardado por lote evita duplicar horarios idénticos. Para editar un horario existente, vuelve a **Horarios por sala** y usa **Editar**.

En **Gestión → Cierres** puedes usar el calendario para una sala o pulsar **Aplicar a varias salas**. El cierre es continuo desde la hora inicial del primer día hasta la hora final del último día. Si afecta reservas confirmadas, revisa la lista y confirma el cierre para conservar esas reservas y bloquear nuevas solicitudes durante el intervalo.

## Preparar la presentación

Usa una base local de demo y arranca el backend con `dev,demo`. Exporta las claves ficticias antes de iniciar Java. Por ejemplo, desde la raíz del repositorio puedes usar estas claves de presentación.

```bash
export ATARI_DEMO_G01_CLAVE=demo-hu04-gestor
export ATARI_DEMO_E01_CLAVE=demo-hu04-estudiante
export ATARI_DEMO_E02_CLAVE=demo-hu05-santa-cruz
export ATARI_DEMO_E03_CLAVE=demo-hu08-prueba
docker compose up -d --wait db
./mvnw -DskipTests package
java -jar atari-api/target/atari-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev,demo
```

En otra terminal, exporta las mismas cuatro variables y ejecuta estos comandos desde `atari/frontend`.

```bash
npm ci
npm run preparar:demo
npm run dev
```

El script imprime la fecha para presentar. Configura la política de prueba y los horarios de las salas A y B. Usa `DEMO-E01` y `DEMO-E02` en sesiones separadas para elegir **Sala de estudio A → 09:00 → 4 h** y probar el conflicto. `DEMO-G01` abre el panel de gestión. `DEMO-E03` tiene una reserva de ejemplo en **Mis reservas**.

### HU-09 · Cancelar o modificar una reserva

En **Mis reservas**, elige **Modificar** para cambiar la sala, la fecha o el horario. Abre **Ver constancia** para comprobar el nuevo horario y el mismo código. Con **Cancelar → Confirmar cancelación**, la reserva queda cancelada y la franja se libera. Ambos cambios quedan registrados en el historial.

Cuando termina el horario de una reserva confirmada, la interfaz muestra **Finalizada** en la lista y la constancia del estudiante y en el panel del gestor. En los reportes se incluye en el total de confirmadas.

El script de demo configura un plazo de **30 minutos antes del inicio** para cada acción. El plazo se toma de la política asociada a cada reserva. La reprogramación evalúa la nueva franja con la política vigente y vincula esa versión a la reserva. Con un plazo sin configurar, la acción se permite hasta antes del inicio. Los plazos institucionales quedan pendientes de aprobación.

### HU-10 · Intervención del gestor

Con `DEMO-G01`, abre **Reservas** en el panel, filtra por sala, fecha de inicio en hora de Bolivia y estado, y abre **Ver detalle**. En la demo, un gestor activo puede reprogramar o cancelar una reserva confirmada que aún no empezó. Debe registrar el motivo, por ejemplo un cierre de la sala o una solicitud del estudiante. El plazo del estudiante no limita una intervención de soporte. Al reprogramar se comprueban la habilitación del estudiante, la política vigente, los horarios, los cierres y los solapamientos.

La bitácora muestra la acción, el gestor de la sesión, la fecha, el motivo y el antes y después. La reserva y su evento se guardan en una sola transacción. El alcance y las causas definitivas de intervención quedan pendientes de aprobación institucional.

| Operación | Ruta |
| --- | --- |
| Listar y filtrar | `GET /api/gestion/reservas` con `salaId`, `fecha` y `estado` opcionales |
| Detalle | `GET /api/gestion/reservas/{id}` |
| Bitácora | `GET /api/gestion/reservas/{id}/historial` |
| Reprogramar | `PATCH /api/gestion/reservas/{id}` con `salaId`, `inicio`, `fin` y `motivo` |
| Cancelar | `POST /api/gestion/reservas/{id}/cancelacion` con `motivo` |

### HU-11 · Reporte de reservas

Con `DEMO-G01`, abre **Estadísticas de reservas**, selecciona un rango de fechas y consulta todas las salas o una en particular. El reporte abre con el mes actual. Muestra el total de reservas confirmadas y canceladas, con el desglose por sala. Los dos extremos del rango se incluyen según la fecha de inicio de cada reserva en hora de Bolivia. El estado es el actual. Una reserva reprogramada cuenta en su sala y fecha nuevas, y un período sin registros devuelve totales en cero.

La API de gestor expone `GET /api/gestion/reportes/reservas` con `desde` y `hasta` en formato `YYYY-MM-DD` y `salaId` opcional.

### Incidencias anónimas y suspensiones de demo

Con una sesión de estudiante, abre una sala y elige **Reportar una incidencia**. Puedes reportar mal uso o una sala reservada aparentemente vacía. El sistema registra la hora de envío y enlaza la reserva en curso si existe. Para reportar desuso debe haber una reserva en curso. Se requiere sesión para enviar el reporte y la identidad de quien lo envía queda fuera del registro.

### HU-13 · Suspensión temporal de demo

Con `DEMO-G01`, abre **Incidencias** y revisa el caso. Si lo confirmas y tiene una reserva asociada, puedes suspender al titular con un motivo y una hora de fin. Deja vacío el inicio para aplicar la suspensión al guardar o indica una fecha y hora futuras. El gestor puede levantar una suspensión programada o vigente con un motivo. Se conservan el responsable y la fecha de cada acción.

La suspensión rige desde el instante de inicio hasta el instante de fin, en hora de Bolivia. Durante ese tiempo, el titular conserva el acceso a su cuenta y sus reservas existentes. La creación y reprogramación se bloquean hasta el vencimiento o levantamiento. La cuenta recupera el permiso si sigue habilitada. Estas operaciones están disponibles en `demo` y `test`. Las causales y los permisos institucionales quedan sujetos a la aprobación de la UPB.

Si el backend escucha en otro puerto, exporta `ATARI_API_URL` con su origen antes de preparar o abrir el frontend. Por ejemplo, `export ATARI_API_URL=http://127.0.0.1:8088`.

## Ficha de sala para estudiantes

Para probar HU-03 y RF-02, abre la misma interfaz e inicia sesión con `DEMO-E01` o `DEMO-E02`. El catálogo agrupa las salas por ubicación. Selecciona una sala para ver su nombre, ubicación, capacidad, equipamiento con cantidades y estado. Si el gestor cambia los datos en otra sesión, usa **Actualizar** para volver a consultar el catálogo y la ficha.

La ficha usa `GET /api/salas/{id}`. El catálogo de la interfaz usa `GET /api/salas?incluirDeshabilitadas=true` para que las salas deshabilitadas sigan siendo consultables e identificables. `GET /api/salas` devuelve las salas habilitadas.

## Disponibilidad para estudiantes

Con HU-04 y RF-03 puedes consultar los horarios de una sala por fecha. Las filas muestran la hora de inicio y el estado. Selecciona una hora **Libre** y elige la duración para ver el intervalo completo antes de confirmar. En móvil, puedes ajustar la fecha en el detalle o volver al catálogo conservando la fecha seleccionada. **Actualizar** vuelve a consultar el estado y conserva la selección si el intervalo elegido sigue libre.

Para la demo se usan bloques de **60 minutos**. Puedes cambiar su duración con `ATARI_DURACION_FRANJA_MINUTOS` antes de iniciar la API. Si la duración máxima de la política es menor, se usa ese valor para dividir los bloques. Cada tramo libre se divide desde su inicio. Los fragmentos más cortos que un bloque, los cierres y los bloques libres ya iniciados se muestran como **No disponible**. Los horarios con reservas confirmadas se muestran como **Ocupada** cuando la sala está habilitada. Una reserva cancelada libera su franja. Las fechas y las horas se interpretan en `America/La_Paz`.

`GET /api/salas/{id}/disponibilidad?fecha=AAAA-MM-DD&porBloques=true` devuelve las franjas para la selección de estudiantes. Las fechas pasadas reciben `422 FECHA_NO_PERMITIDA`. Los límites de anticipación de la política vigente se validan al confirmar. El panel de gestión consulta los tramos continuos sin el parámetro `porBloques`.

## Confirmación de reserva

En **Salas**, elige una fecha y una franja **Libre**. Si hay bloques libres consecutivos, ajusta la duración hasta el máximo vigente. Revisa la sala, la fecha y el horario antes de pulsar **Confirmar reserva**. El éxito aparece tras el guardado. Para probar un conflicto, usa sesiones separadas de `DEMO-E01` y `DEMO-E02`, selecciona la misma franja en ambas y confirma simultáneamente. Una recibe la confirmación y la otra recibe un aviso y vuelve a consultar esa sala y fecha.

`POST /api/reservas` usa al estudiante de la sesión y devuelve `201` al confirmar. La API vuelve a comprobar horario, cierres y solapamientos. Devuelve `409 RESERVA_SOLAPADA` cuando la franja ya está ocupada y `422` con el motivo cuando un límite de la política vigente se excede. Para ensayar una demo recién iniciada, publica una política con el gestor, espera a que entre en vigencia y configura un horario para la sala elegida.

Los límites opcionales se aplican cuando la política los contiene. El cupo simultáneo cuenta las reservas confirmadas pendientes o en curso. El cupo por período cuenta las reservas confirmadas que comienzan en el mismo día, semana de lunes a domingo o mes de la franja solicitada, en hora de Bolivia.

## Políticas de reserva

En **Gestión → Políticas** puedes revisar la versión vigente, las programadas y las anteriores. Usa **Copiar límites al formulario** para preparar un cambio y elige cuándo comienza a regir la nueva versión. La API obtiene el autor de la sesión del gestor y valida la vigencia, los límites y la coherencia entre cupo y período. Cada reserva conserva la versión con la que se confirmó.

Para la demo del plan, configura **240 minutos** de duración máxima, **4320 minutos** de anticipación máxima y **1** reserva por período **Día**. La anticipación se calcula entre la solicitud y el inicio de la reserva. Los máximos son inclusivos. Los valores institucionales requieren aprobación de la UPB.

`GET /api/gestion/politicas` devuelve las versiones publicadas y el identificador de la vigente. Para publicar de inmediato, envía `activarAhora: true`. Para programar, envía `vigenteDesde` con zona u offset. El `PUT` y el `DELETE` operan sobre versiones programadas sin reservas asociadas. Los cambios en las reglas vigentes se publican como una versión nueva.

## Constancias y mis reservas

Después de una confirmación, la constancia muestra el código registrado, la sala, la fecha, el horario de Bolivia y el estado de la reserva. La sección **Mis reservas** permite volver a consultar las constancias de la misma cuenta.

`GET /api/reservas` lista las reservas del estudiante autenticado. `GET /api/reservas/{id}/constancia` consulta una reserva propia. Una sesión de otro estudiante recibe `404` al pedir esa constancia. Para verificar la titularidad, confirma una reserva con `DEMO-E01` y repite la consulta con `DEMO-E02` en otra sesión.

## Fallos de confirmación y ayuda

La pantalla conserva la sala y la fecha ante un rechazo. Si otra sesión ocupa la franja, actualiza los horarios. Si se incumple una política, muestra el límite indicado por la API. Ante un fallo técnico, pide revisar **Mis reservas** antes de reintentar y muestra la referencia devuelta por el servidor cuando está disponible.

Configura `VITE_ATARI_AYUDA_URL` con el canal de ayuda del entorno antes de iniciar Vite o compilar el frontend. Admite una URL HTTP, HTTPS o `mailto:`. Para la demo se puede usar el repositorio del curso y compartir solo la referencia de soporte. El contacto institucional requiere confirmación de la UPB.

Un fallo técnico de `POST /api/reservas` devuelve `500 GUARDADO_RESERVA_FALLIDO` con `codigoCorrelacion`. Tras terminar la transacción de reserva, la aplicación registra la referencia, operación, código y tipo de excepción, con el estado SQL cuando corresponde. La incidencia queda en `incidencias_tecnicas` en una transacción independiente. Si PostgreSQL no permite guardarla, la referencia sigue disponible en los logs. `./mvnw verify` comprueba PF-07 simulando un error posterior a la escritura y verificando el rollback, la ausencia de constancia y el registro depurado.

## Medición de disponibilidad

`GET /api/salud` responde `204` cuando la aplicación puede consultar PostgreSQL y `503` cuando esa comprobación falla. Para RNF-05, la sonda debe consultar esa ruta a través del mismo origen que usa el estudiante, una vez por minuto y con un plazo de 5 segundos. Registra el instante, el código HTTP o el plazo agotado y la latencia de la respuesta.

Calcula el porcentaje mensual en hora de Bolivia dividiendo los minutos con `204` entre los minutos evaluados dentro de los horarios publicados. Excluye únicamente los períodos de mantenimiento de plataforma anunciados con sus horas de inicio y fin. Registra los intervalos sin datos de la sonda para identificar mediciones incompletas. El equipo técnico de la demo puede ensayar la sonda localmente. La UPB debe designar al responsable operativo y la meta preliminar del 99 % se valida tras un mes de despliegue.

## CRUD de gestión

Usa una sesión de `DEMO-G01` para operar el CRUD de la demo. La API comprueba en la base de datos que la cuenta sigue activa y conserva el permiso de gestor.

Los recursos de la tabla permiten crear con `POST`, consultar un registro con `GET`, reemplazar sus campos editables con `PUT` y eliminarlo con `DELETE`. Un `POST` exitoso devuelve la URL del nuevo registro en `Location`. Las reservas se modifican mediante las operaciones auditadas de HU-10 y su bitácora se puede consultar.

| Recursos | Forma de consultar, actualizar y eliminar |
| --- | --- |
| `usuarios-universitarios`, `salas`, `equipamientos`, `horarios-sala`, `cierres-sala`, `politicas`, `incidencias-tecnicas` | `/api/gestion/{recurso}/{id}` |
| `perfiles-estudiante` | `/api/gestion/perfiles-estudiante/{usuarioId}` |
| `salas-equipamientos` | `/api/gestion/salas-equipamientos/{salaId}/{equipamientoId}` |

Las claves, las fechas de registro y los códigos de constancia se asignan según el esquema. El `PUT` conserva los identificadores y esos valores generados. PostgreSQL protege las relaciones entre registros y las reservas solapadas. Antes de guardar una reserva confirmada, la API comprueba que el estudiante está activo y habilitado. El flujo estudiantil también comprueba los límites de la política vigente.
