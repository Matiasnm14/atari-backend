# Plan de implementación para Codex

## 1. Propósito y alcance

Desarrollar desde cero el nuevo servicio web de reserva de salas de estudio de la Universidad Privada Boliviana (UPB). Atari, el servicio anterior, sirve de referencia para los problemas detectados con estudiantes y gestores. El estudiante debe poder saber qué sala y horario están disponibles, confirmar su reserva y consultar una constancia. El gestor debe poder configurar las condiciones que determinan esa disponibilidad.

| Perfil | Necesidad |
| --- | --- |
| Estudiante | Identificarse con su código universitario, consultar salas, reservar y gestionar sus propias reservas conforme a las reglas vigentes. |
| Gestor | Mantener salas, equipamiento, horarios, cierres y reglas. En el segundo incremento podrá intervenir sobre reservas y consultar reportes. |
| Responsable técnico | Desplegar el sistema, verificar su disponibilidad y diagnosticar fallos con datos depurados. |

| Entrega | Objetivo | Historias |
| --- | --- | --- |
| Incremento 1 | Entregar el recorrido de consulta, reserva y constancia, con panel de gestor y control de solapamientos. | HU-01 a HU-08 |
| Incremento 2 | Permitir cancelar o modificar reservas y ofrecer gestión administrativa con historial y reportes. | HU-09 a HU-11 |
| Alcance condicionado | Evaluar acceso fuera del campus y suspensión temporal una vez que la UPB autorice cada capacidad. Estas dos historias siguen en el backlog. | HU-12 y HU-13 |

## 2. Cómo ejecutar el plan en el repositorio

1. Inspeccionar `README.md`, `AGENTS.md`, los manifiestos, la estructura del proyecto y el estado de Git. Si ya hay código, identificar qué historias están completas, parciales o pendientes mediante el código y las pruebas. Si el repositorio está vacío, iniciar la base descrita en la sección 3.
2. Implementar por historia o por conjunto pequeño de historias que necesiten una integración común. Registrar en el cambio los IDs HU y RF, los criterios aceptados y las pruebas ejecutadas. Conservar los IDs originales del backlog de U2-S15 y U2-S17.
3. Completar y verificar el flujo del Incremento 1 antes de ampliar el alcance del Incremento 2. El frontend puede trabajar en paralelo con datos simulados acordados en el contrato REST. Usar PostgreSQL real para las pruebas de persistencia y concurrencia.
4. Si una decisión del negocio sigue abierta, documentar el supuesto usado en desarrollo y aplicar una configuración de prueba explícita. Registrar las decisiones pendientes de la UPB antes de habilitar el uso institucional.

### Secuencia de implementación

| Orden | Trabajo | Resultado verificable |
| --- | --- | --- |
| 0 | Aplicación base, migraciones, configuración local, datos de prueba y contratos REST iniciales. | Arranque reproducible del frontend, backend y base de datos. |
| 1 | HU-01, HU-02 y HU-08. Identidad, permisos, panel de salas y reglas. | El gestor publica condiciones y las cuentas ficticias tienen los permisos previstos. |
| 2 | HU-03 y HU-04. Ficha y disponibilidad. | La vista refleja el catálogo, horarios, cierres y reservas confirmadas. |
| 3 | HU-05, HU-06 y HU-07. Confirmación, constancia y recuperación de errores. | Reserva persistida, conflicto controlado y constancia consultable. |
| 4 | Pruebas y demo del Incremento 1. | Evidencia PF-01 a PF-08 y PN-01. Demo con dos PC sobre la misma instancia. |
| 5 | HU-09 y HU-10. Cambios e intervención con historial. | Cancelación, modificación y cambios administrativos consistentes y auditables. |
| 6 | HU-11. Reportes y regresión. | Totales verificables por período y sala, con acceso de gestor. |

## 3. Arquitectura y base técnica

| Componente | Implementación |
| --- | --- |
| Interfaz | React, TypeScript y Vite para estudiantes y gestores. Material UI es la biblioteca de componentes propuesta. Diseñar primero para móvil, con estados de disponibilidad distinguibles por texto. |
| API | Spring Boot como aplicación modular con REST y JSON. Organizar por identidad, catálogo, disponibilidad, políticas, reservas, incidencias, gestión y reportes. Spring Security aplica autenticación, permisos por rol y propiedad de los registros. |
| Datos | PostgreSQL. Versionar las migraciones y revisarlas contra el DBML de UUID actualizado. Si el repositorio está vacío, usar Flyway para las migraciones y Java 21 con Maven Wrapper para el backend. |
| Despliegue | Docker Compose con `frontend` (Caddy y archivos de React), `backend` (Spring Boot) y `db` (PostgreSQL con volumen). Caddy entrega la interfaz y dirige `/api/` a `backend:8080`. PostgreSQL queda accesible por `db:5432` dentro de la red de Compose. |

Para un repositorio vacío, la estructura propuesta es `frontend/`, `backend/`, `infra/` y `docs/`, con `compose.yaml` y `README.md` en la raíz. Si el proyecto ya tiene una estructura equivalente, usar sus convenciones. Documentar cómo arrancar, ejecutar pruebas y preparar los datos de demo. Usar la misma ruta relativa `/api` en el navegador y conservar ese prefijo al reenviar al backend. Configurar el fallback de navegación de React para rutas de interfaz y separar esas rutas de las respuestas de la API.

En la VPS, publicar la entrada web por HTTPS y conservar backend y base de datos en la red de Compose. Configurar dominio, credenciales mediante variables de entorno o secretos y persistencia fuera del ciclo de vida de los contenedores. Prever copias de PostgreSQL fuera de la VPS y una prueba de restauración antes del piloto. La demo puede usar la VPS o una instancia local compartida. Esa demo con cuentas ficticias es independiente de la autorización para abrir el servicio institucional fuera del campus.

### Decisiones de datos que deben respetarse

- Las claves primarias y foráneas son `uuid`. En entidades con ID propio se genera desde Hibernate con `@Id`, `@GeneratedValue`, `@UuidGenerator` y `java.util.UUID`. Las claves compartidas y compuestas reutilizan los UUID relacionados. La aplicación también asigna `codigo_constancia` antes de persistir. En las migraciones cada columna UUID carece de un generador por defecto de PostgreSQL.
- `codigo_universitario` es texto único para conservar letras y ceros iniciales. Sirve para identificar la cuenta durante la autenticación, que además verifica su credencial. Las cuentas ficticias se cargan en demo y pruebas y se autentican con contraseñas almacenadas como hash. La Paz y Santa Cruz siguen la misma regla de elegibilidad. Preparar un adaptador para la fuente institucional cuando esté autorizada. `pendiente` y `no_habilitado` impiden confirmar una reserva.
- Usar `usuarios_universitarios` y `perfiles_estudiante` para identidad. Usar `salas`, `equipamientos`, `salas_equipamientos`, `horarios_sala` y `cierres_sala` para catálogo. Usar `politicas_reserva`, `reservas`, `historial_reserva` e `incidencias_tecnicas` para reglas, reservas, auditoría e incidencias. El DBML también prevé `suspensiones_estudiante` para HU-13.
- Los intervalos son `[inicio, fin)`. Una franja que termina a las 11:00 y otra que comienza a las 11:00 pueden coexistir. Interpretar el horario semanal y los límites diarios en `America/La_Paz`. Almacenar instantes con `timestamptz` y enviar fechas ISO 8601 con zona u offset en los contratos para instantes.
- Las políticas se publican por versión. Elegir la última versión vigente al iniciar una nueva solicitud y guardar su ID en la reserva. Publicar una política nueva conserva las reservas anteriores. Los parámetros de demo y de producción se configuran por separado.
- Mantener la restricción de exclusión del DBML para reservas `confirmada`. Aplicarla como migración después de crear `reservas`. Comprobar que la infraestructura permite `btree_gist` y reportar un bloqueo técnico si el entorno objetivo no permite habilitarlo.

```sql
CREATE EXTENSION IF NOT EXISTS btree_gist;
ALTER TABLE public.reservas
  ADD CONSTRAINT reservas_confirmadas_sin_solapamiento
  EXCLUDE USING gist (
    sala_id WITH =,
    tstzrange(inicio, fin, '[)') WITH &&
  ) WHERE (estado = 'confirmada');
```

### Reglas de integración

- Calcular disponibilidad a partir de salas habilitadas, horarios, cierres y reservas confirmadas. Usar los estados `LIBRE`, `OCUPADA` y `NO_HABILITADA` en el contrato de interfaz. Volver a validar el horario completo, la elegibilidad y la política en servidor al confirmar, aunque el navegador haya mostrado una franja libre.
- Registrar la reserva en una transacción. Serializar las operaciones que consumen cupo por estudiante y coordinar las reservas, cierres y cambios de horario con un bloqueo por sala. Si una operación toca varias salas, adquirir sus bloqueos en orden de UUID. Mantener el mismo orden de adquisición en las operaciones de I2. La restricción de PostgreSQL protege la reserva incluso ante dos escrituras superpuestas. Traducir la violación de esa restricción a un conflicto de negocio.
- Obtener la identidad y los permisos de la sesión. Validar en servidor la titularidad de la reserva y de su constancia. Para una SPA del mismo origen se propone una sesión de Spring Security con cookie `HttpOnly` y `Secure` en HTTPS, más protección CSRF para escrituras. Mantener las cuentas de demo limitadas al entorno destinado a la prueba.
- Usar respuestas de error con un código estable y un mensaje comprensible. Diferenciar falta de sesión (`401`), falta de permiso o habilitación (`403`), conflicto de franja (`409`), regla de reserva incumplida (`422`, propuesto) y fallo no previsto (`5xx`). Mostrar la constancia solo tras confirmar el guardado. Ante conflicto, recargar la disponibilidad. Ante un fallo técnico, conservar un ID de correlación y registrar detalle depurado después del rollback. Si la base de datos está indisponible, usar los logs de aplicación para el diagnóstico.

### Contrato REST inicial propuesto

Adoptar las rutas y convenciones existentes si el repositorio ya las define. Acordar los DTO y errores antes de integrar la interfaz.

| Flujo | Rutas de referencia |
| --- | --- |
| Sesión | `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`. Proveer al frontend el token CSRF mediante el mecanismo de Spring Security elegido. |
| Catálogo | `GET /api/salas`, `GET /api/salas/{id}`, `GET /api/salas/{id}/disponibilidad?fecha=AAAA-MM-DD`. |
| Panel de gestor | `/api/gestion/salas`, sus horarios y cierres, y `/api/gestion/politicas`. Aplicar operaciones de mantenimiento y comprobar el permiso de gestor en cada escritura. |
| Reservas y constancias | `POST /api/reservas`, `GET /api/reservas` para las propias, `GET /api/reservas/{id}/constancia`. El cuerpo de creación identifica la sala y el intervalo. El estudiante se obtiene de la sesión. |
| Cambios en I2 | `POST /api/reservas/{id}/cancelacion`, `PATCH /api/reservas/{id}` para reprogramar. `/api/gestion/reservas` para consultas e intervenciones autorizadas y `/api/gestion/reportes/reservas` para agregaciones. |

## 4. Incremento 1

### HU-01. Identificación y habilitación

**Historia.** Como estudiante, quiero identificarme y validar mi habilitación para poder reservar.

**RF-01. Prioridad alta.** Depende de cuentas y perfiles ficticios para el incremento. La conexión real depende de la fuente institucional autorizada.

**Implementación.** Crear autenticación y sesión, exponer el usuario actual y separar la autenticación de la habilitación para confirmar. Identificar al gestor por el permiso registrado y validar elegibilidad en servidor al reservar.

**Aceptación (CA-01, CA-02 y PF-01).** Una cuenta habilitada avanza a la confirmación. Una cuenta no habilitada recibe una denegación de reserva. Una credencial inválida no abre sesión.

### HU-02. Gestión de salas, horarios y cierres

**Historia.** Como gestor, quiero administrar salas, horarios y cierres para publicar disponibilidad confiable.

**RF-09. Prioridad alta.** Depende del rol de gestor y del catálogo inicial.

**Implementación.** Crear el panel para mantener datos de la sala, habilitación, equipamiento, horarios semanales y cierres temporales con motivo. Antes de aplicar un cambio que afecta reservas confirmadas, mostrar la advertencia y conservar las reservas existentes para resolver el caso. Coordinar la escritura con el bloqueo de sala.

**Aceptación (CA-03 a CA-05 y PF-02, PF-03).** Los cambios del gestor se reflejan en disponibilidad. La API deniega escrituras a un estudiante. Ante un cierre que afecta una reserva existente, se informa el conflicto sin cancelar automáticamente.

### HU-03. Ficha de sala

**Historia.** Como estudiante, quiero consultar capacidad y equipamiento para elegir una sala adecuada.

**RF-02. Prioridad alta.** Depende de HU-02. Un catálogo precargado permite probar la ficha de forma independiente.

**Implementación.** Exponer el catálogo y el detalle, y mostrar nombre, ubicación, capacidad, equipamiento y estado de habilitación.

**Aceptación (CA-06 y PF-04).** La ficha coincide con la información persistida e identifica una sala deshabilitada.

### HU-04. Consulta de disponibilidad

**Historia.** Como estudiante, quiero ver franjas libres, ocupadas y no habilitadas para escoger un horario válido.

**RF-03. Prioridad alta.** Depende de HU-02 y de los datos de horarios, cierres y reservas. Usar reservas precargadas antes de integrar HU-05.

**Implementación.** Consultar por sala y fecha. Mostrar franjas y sus estados con etiquetas accesibles. Permitir seleccionar una franja libre. Usar una duración de franja configurable y documentada para pruebas si el equipo todavía no definió el tamaño de los bloques.

**Aceptación (CA-07 y PF-04).** La respuesta coincide con el horario de la sala, los cierres y las reservas confirmadas de la fecha seleccionada. La interfaz solo permite elegir franjas libres.

### HU-05. Confirmación sin solapamientos

**Historia.** Como estudiante, quiero confirmar una reserva para asegurar la franja elegida.

**RF-04. Prioridad alta.** Depende de HU-01, HU-04 y HU-08 y de la restricción PostgreSQL.

**Implementación.** Recibir la solicitud, adquirir los bloqueos en orden, validar elegibilidad, sala, horario, intervalo, cierre y política, persistir y devolver el resultado. Actualizar la disponibilidad luego de confirmar. Si otra solicitud tomó la franja, devolver `409` con un mensaje claro.

**Aceptación (CA-08, CA-09 y PF-05, PF-06).** Una solicitud válida genera una reserva confirmada. Dos solicitudes sobre la misma sala y franja superpuesta producen exactamente una reserva. Dos franjas consecutivas se pueden registrar si cumplen las demás reglas.

### HU-06. Constancia de reserva

**Historia.** Como estudiante, quiero recibir y consultar una constancia para comprobar que mi reserva quedó registrada.

**RF-05. Prioridad alta.** Depende de HU-05 y de una reserva persistida.

**Implementación.** Generar el código único de constancia en la aplicación y almacenarlo con la reserva. Presentar código, sala, fecha, horario y estado. Validar titularidad en la consulta. Mostrar la constancia después del commit.

**Aceptación (CA-10 y PF-05).** La constancia coincide con la base y se puede volver a consultar. Otro estudiante carece de acceso a ella.

### HU-07. Resultado de fallos y ayuda

**Historia.** Como estudiante, quiero saber qué ocurrió si no puedo reservar y cómo pedir ayuda.

**RF-13. Prioridad alta.** Depende de HU-05, el registro técnico y un canal de ayuda configurado para el entorno.

**Implementación.** Distinguir franja ocupada, regla incumplida y fallo técnico con mensajes y acciones acordes. En un fallo de guardado, avisar que la operación no se completó, mostrar la vía de ayuda y registrar la incidencia con correlación. Preparar el caso de fallo controlado dentro del entorno de pruebas.

**Aceptación (CA-11 y PF-07).** Ante fallo controlado no queda reserva ni constancia. Aparecen el aviso y la ayuda configurada. La evidencia técnica excluye credenciales, tokens y datos personales.

### HU-08. Configuración de límites

**Historia.** Como gestor, quiero configurar límites de duración, cantidad y anticipación para aplicar las reglas de reserva.

**RF-07. Prioridad alta.** Depende del rol de gestor y una política de prueba. La UPB debe aprobar los valores de producción.

**Implementación.** Ofrecer en el panel la publicación de políticas con duración máxima, anticipación y cantidad por período. Validar límites y coherencia de parámetros. Aplicar la política vigente al confirmar y devolver la regla que incumplió la solicitud. Tratar los límites opcionales según los campos del DBML.


**Política de prueba.** La duración máxima es de 4 horas (240 minutos) para cubrir pausas largas entre clases. Se puede reservar hasta 72 horas antes del inicio de la franja (4320 minutos), medidas desde el momento de la solicitud. El cupo es de una reserva vigente por estudiante por día.

**Aceptación (CA-12 y PF-08).** Un gestor cambia una regla desde el panel. Las nuevas solicitudes se evalúan con esa versión cuando entra en vigor y los rechazos explican el motivo. Las reservas previas conservan sus datos. Con una sala libre y cupo disponible, se admite una reserva de exactamente 4 horas solicitada con exactamente 72 horas de anticipación. Comprobar por separado que superar cualquiera de esos máximos produce un rechazo.

## 5. Incremento 2

### HU-09. Cancelación y modificación

**Historia.** Como estudiante, quiero cancelar o modificar una reserva para ajustar mis planes dentro del plazo permitido.

**RF-06. Prioridad alta.** Depende de HU-05 y HU-08.

**Implementación.** Mostrar las acciones sobre reservas propias. Validar titularidad, estado y plazo. Al cancelar, cambiar el estado y guardar `cancelada_en`. Al modificar, editar la reserva existente, conservar su ID y código de constancia y volver a aplicar disponibilidad, límites y control de solapamiento. Excluir la propia reserva al reevaluar el cupo de un cambio. Guardar el evento en la misma transacción.

**Aceptación.** Cancelar dentro del plazo libera la franja. Una modificación válida mantiene una sola reserva y actualiza la constancia. Una modificación rechazada deja intacto el registro original. Se deniegan reservas ajenas y solicitudes fuera de plazo.

**Pruebas.** Cancelación exitosa y fuera de plazo, modificación válida y con conflicto, acceso ajeno, actualización de constancia, historial y reintentos de una reserva ya cancelada.

### HU-10. Intervención administrativa con bitácora

**Historia.** Como gestor, quiero consultar e intervenir sobre reservas para resolver incidencias justificadas.

**RF-10. Prioridad media.** Depende de HU-02 y HU-05. Reutiliza las operaciones de reserva y el historial de HU-09.

**Implementación.** Crear búsqueda por sala, fecha y estado. Habilitar las intervenciones que autorice la UPB, exigir motivo y persistir el actor de la sesión, fecha, acción y estados anterior y posterior sin información sensible. Aplicar las invariantes de disponibilidad incluso en la vía administrativa.

**Aceptación.** Una intervención válida guarda el actor, fecha y motivo, actualiza el estado visible y queda auditada. Sin permiso o motivo se deniega la intervención. Si falla la operación, no queda una auditoría de cambio exitoso.

**Pruebas.** Intervención autorizada, intento por estudiante, motivo ausente, rechazo por solapamiento y consistencia entre historial y reserva.

### HU-11. Reportes por período

**Historia.** Como gestor, quiero consultar reportes por período para conocer el uso de las salas.

**RF-11. Prioridad media.** Depende de HU-05 y HU-10. Integrar los estados que genera HU-09 para validar los conteos de reservas canceladas.

**Implementación.** Crear consulta por rango y sala y agregar reservas confirmadas y canceladas por separado. Proponer para el análisis inicial el inicio de la franja en hora de La Paz como fecha de agrupación. Los indicadores describen reservas del sistema. Medir uso presencial requeriría una fuente adicional.

**Aceptación.** Los totales coinciden con un conjunto de prueba conocido, distinguen confirmadas y canceladas y respetan permisos. Los rangos sin datos y los límites de fecha tienen resultados definidos.

**Pruebas.** Conteo por sala y período, franja en el borde del rango, cancelación y modificación reflejadas en los totales, rango sin datos y acceso por estudiante.

### Historias condicionadas a autorización institucional

| HU | Historia | Dependencias y criterio de aceptación |
| --- | --- | --- |
| HU-12 / RF-08 | Como estudiante, quiero acceder fuera del campus para reservar cuando no estoy en la UPB. | Prioridad por decidir. Depende de HU-01, HU-05 y de una política de red y seguridad aprobada. Tras la autorización, verificar desde una red externa la autenticación, HTTPS, los mismos permisos y límites de reserva. |
| HU-13 / RF-12 | Como gestor autorizado, quiero aplicar una suspensión temporal para hacer cumplir una política institucional. | Prioridad por decidir. Depende de HU-01, HU-10 y de la aprobación de la política. Tras la autorización, registrar motivo, inicio, fin, responsable y levantamiento. Verificar que se bloquean nuevas reservas durante la vigencia y se recupera la elegibilidad cuando termina o se levanta, si las demás condiciones se cumplen. |

## 6. Pruebas, cierre y demostración

### Verificación automatizada y manual

- Backend. Cubrir elegibilidad, límites de duración, anticipación y cupo, permisos, cambios de estado y límites de intervalos. Usar un reloj controlado en pruebas de fechas. Ejecutar migraciones y pruebas de integración sobre PostgreSQL con la misma restricción de exclusión que el despliegue. En PF-06, enviar dos solicitudes solapadas con sesiones separadas y una barrera común. Comprobar las respuestas, la persistencia de una sola reserva y la consulta de disponibilidad posterior.
- Frontend. Verificar consultas, estados de carga y error, selección de franja, pantalla de constancia, experiencia móvil, operación del panel y recuperación cuando otro estudiante ocupa el horario. Repetir el recorrido que ya funcionaba después de incorporar cambios del Incremento 2.
- Evidencias. Registrar versión o commit, entorno, caso, resultado obtenido y evidencia depurada. Distinguir pruebas ejecutadas de objetivos de validación pendientes. Una historia se cierra con sus criterios comprobados, migraciones aplicables, permisos verificados y cambios documentados cuando afectan el contrato o el arranque.

| RNF | Criterio de U2-S17 | Evidencia |
| --- | --- | --- |
| RNF-01 / PN-01 | A 360, 768 y 1366 px, sin desplazamiento horizontal ni controles recortados en el flujo de reserva. | Capturas y recorrido de consulta, reserva y constancia. |
| RNF-02 / PN-02 | Al menos 8 de 10 estudiantes completan la reserva sin ayuda en un máximo de 3 minutos. | Tiempos y observaciones de la prueba con estudiantes. |
| RNF-03 / PN-03 | Con 30 usuarios simultáneos, al menos el 95 % de consultas tarda menos de 2 s y el 95 % de confirmaciones menos de 3 s. | Prueba de carga con entorno, tiempos y errores registrados. Usar franjas distintas para medir confirmaciones exitosas. Repetir en I2. |
| RNF-04 / PN-04 | HTTPS en el entorno expuesto y registros sin datos de autenticación sensibles. | Inspección de TLS y de logs depurados en cada incremento. |
| RNF-05 / PN-05 | Disponibilidad mensual de al menos 99 % en los horarios publicados, excluidos los mantenimientos anunciados. | Instrumentación y medición durante un mes tras el despliegue. |

Los umbrales y las condiciones de medición se revisarán con el cliente y el responsable técnico antes del piloto. Para la demo inicial, preparar la evidencia de PF-01 a PF-08 y PN-01. PN-05 necesita un mes de observación.

### Guion de demo del Incremento 1

1. Preparar una única instancia y abrirla desde dos PC con sesiones separadas. Cargar `DEMO-G01` como gestor y estudiantes habilitados `DEMO-E01` de La Paz y `DEMO-E02` de Santa Cruz. Ambas cuentas empiezan sin reservas para la fecha de la demo. Para ensayar la denegación de PF-01, deshabilitar un perfil de prueba después de abrir su sesión y comprobar que su siguiente solicitud recibe `403`.
2. Cargar Sala A con capacidad seis y proyector. Fijar horario de 09:00 a 12:00 para el día siguiente. Configurar, solo como datos de prueba, duración máxima de 4 horas, una reserva vigente por estudiante por día y anticipación máxima de 72 horas.
3. En la PC 1, el gestor guarda la política y cierra de 11:00 a 12:00. En la PC 2, el estudiante comprueba el cierre y que la franja de 10:00 a 11:00 sigue libre.
4. En la PC 1, cambiar a `DEMO-E01`. En la PC 2, usar `DEMO-E02`. Ambos seleccionan Sala A de 10:00 a 11:00 y confirman a una señal. Una PC recibe la constancia y la otra el aviso de conflicto. Al recargar, la franja aparece ocupada y la base registra una sola reserva confirmada.
5. Cerrar mostrando la evidencia reproducible de PF-06. Si la demo se ensaya con un prototipo, identificar el resultado como esperado y registrar por separado las pruebas que se hayan ejecutado realmente.

## 7. Decisiones pendientes y fuentes

Confirmar con la UPB el proveedor de identidad, los límites y plazos definitivos, los canales de ayuda y los permisos de intervención administrativa. Para I2, definir qué versión de política rige el plazo de cancelar o modificar. Como supuesto de prueba, usar la política asociada a la reserva para el plazo de acción y la política vigente para validar una franja nueva. Registrar la política anterior y la aplicada si se reprograma. Acordar también el entorno de demo y el entorno institucional de despliegue.

- [U2-S15, diseño de solución y backlog](https://chatgpt.com/library?file_id=libfile_9649563e59108191ab9c6bd29ca81c36&account_id=personal). Historias, requisitos y alcance de los incrementos.
- [U2-S17, preparación del primer incremento](https://chatgpt.com/library?file_id=libfile_122a466cff248191ae60f94a6dfe6e9d&account_id=personal). Criterios, arquitectura, pruebas y guion de demo.
- [Reserva_Salas_UPB(1).dbml, versión con UUID generados por la aplicación](https://chatgpt.com/library?file_id=libfile_b489159bd9c881919444c13b70f23580&account_id=personal). Modelo de datos y restricción de solapamiento.
