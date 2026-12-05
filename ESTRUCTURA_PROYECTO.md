# Estructura del proyecto y guía para replicarlo

Este documento describe la organización de **EZO-CerIII** y cómo reutilizarla en otro backend. La base es un proyecto Java con Spring Boot y Maven, dividido en tres módulos: `data`, `core` y `ezo-api`.

La estructura se obtuvo de los archivos del repositorio. Los ejemplos para el nuevo proyecto son plantillas y deben adaptarse al dominio y a su configuración.

## 1. Tecnologías declaradas

| Tecnología | Uso en el proyecto |
| --- | --- |
| Java 21 | Versión configurada en el POM padre. |
| Spring Boot 4.0.6 | POM padre y configuración de la aplicación. |
| Maven | Compilación y gestión de los tres módulos; el wrapper apunta a Maven 3.9.15. |
| Spring Web MVC | Controladores HTTP y API REST. |
| Spring Data JPA / Hibernate | Persistencia, relaciones y consultas. |
| PostgreSQL | Base de datos; Docker Compose utiliza la imagen `postgres:15`. |
| Spring Security + JJWT 0.12.6 | Autenticación con JWT y autorización. |
| Lombok | Generación de constructores, getters, setters y otras utilidades. |
| Jakarta Validation | Restricciones de validación en DTOs. |
| Quartz | Infraestructura de tareas programadas. |
| Spring Mail + Thymeleaf | Correo y plantillas HTML. |
| Spring Cache + Caffeine | Infraestructura de caché. |
| Springdoc OpenAPI 2.7.0 | Dependencia para documentación de la API. |
| Spring Boot Actuator | Endpoints de administración y monitoreo. |
| dotenv-java 3.0.0 | Carga de variables desde `.env`. |

Estas versiones describen la configuración actual; este documento no certifica su compatibilidad ni una ejecución exitosa de la aplicación.

## 2. Árbol de carpetas actual

El árbol muestra los directorios relevantes y archivos representativos. No enumera todas las clases ni incluye `.git`, archivos del IDE o resultados de compilación.

```text
EZO-CerIII/
├── pom.xml                              # POM padre y lista de módulos
├── mvnw                                 # Maven Wrapper para Linux/macOS
├── mvnw.cmd                             # Maven Wrapper para Windows
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
├── docker-compose.yml                   # Servicio PostgreSQL
├── .gitignore
├── .gitattributes
├── .env                                 # Configuración local, ignorada por Git
│
├── data/
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/upb/ezo/repository/
│       │   ├── entity/                   # Entidades JPA
│       │   │   ├── Articulo.java
│       │   │   ├── Usuario.java
│       │   │   ├── Factura.java
│       │   │   └── ...
│       │   ├── entityID/                 # Claves primarias compuestas
│       │   │   ├── FacturaCopiaId.java
│       │   │   ├── FacturaMetodoId.java
│       │   │   └── WishlistArticuloId.java
│       │   ├── repos/                    # Interfaces Spring Data JPA
│       │   │   ├── ArticuloRepository.java
│       │   │   ├── UserRepository.java
│       │   │   └── ...
│       │   ├── dto/
│       │   │   ├── request/              # Datos de entrada
│       │   │   ├── response/             # Datos de salida
│       │   │   └── OKAuthDto.java
│       │   └── enums/                    # Enumeraciones del dominio
│       └── resources/
│           ├── META-INF/maven/archetype.xml
│           └── archetype-resources/      # Recursos de plantilla Maven
│
├── core/
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/upb/ezo/
│       │   ├── service/                  # Lógica de negocio
│       │   │   ├── ArticuloService.java
│       │   │   ├── UsuarioService.java
│       │   │   ├── FacturaService.java
│       │   │   ├── EmailService.java
│       │   │   ├── UserDetailsServiceImpl.java
│       │   │   ├── ...
│       │   │   ├── exception/            # Excepciones propias
│       │   │   └── integracion/          # Modelos de integración externa
│       │   ├── implementation/           # Cliente y modelos de Stereum
│       │   │   ├── StereumApi.java
│       │   │   ├── StereumRequest.java
│       │   │   ├── StereumResponse.java
│       │   │   └── ...
│       │   └── config/
│       │       ├── EmailSetting.java
│       │       └── MailContentBuilder.java
│       └── resources/
│           ├── templates/mailPassword.html
│           ├── images/                  # Imágenes para los correos
│           ├── META-INF/maven/archetype.xml
│           └── archetype-resources/
│
└── ezo-api/
    ├── pom.xml
    └── src/main/
        ├── java/edu/upb/ezo/
        │   ├── EzoApplication.java       # Punto de entrada
        │   ├── DataInitializer.java      # Datos iniciales y registro de job
        │   ├── controller/              # Endpoints REST
        │   │   ├── ArticuloController.java
        │   │   ├── UsuarioController.java
        │   │   ├── AuthController.java
        │   │   ├── JobController.java
        │   │   └── ...
        │   ├── config/
        │   │   ├── WebSecurityConfiguration.java
        │   │   ├── JwtTokenProvider.java
        │   │   ├── JwtTokenFilter.java
        │   │   ├── CorsFilter.java
        │   │   ├── InjectConfiguration.java
        │   │   └── OpenApiConfig.java
        │   ├── job/                     # Implementaciones de trabajos Quartz
        │   │   ├── EmailSenderJob.java
        │   │   └── VerifyCopias.java
        │   └── quartz/
        │       ├── CronExpressionConstant.java
        │       ├── AAA.java              # Clase vacía
        │       ├── config/              # Factories de jobs y triggers
        │       └── service/             # Gestión de jobs, DTOs y listeners
        └── resources/
            ├── application.properties   # Existe localmente; ignorado por Git
            ├── banner.txt
            ├── META-INF/maven/archetype.xml
            └── archetype-resources/
```

Los `App.java` y `AppTest.java` dentro de `archetype-resources` son recursos de plantilla. No equivalen a código o pruebas en los directorios normales `src/main/java` y `src/test/java`. Actualmente los tres módulos no tienen un directorio `src/test` propio.

## 3. Arquitectura y dependencias

```text
Dependencias entre módulos:

ezo-api ──depende de──> core ──depende de──> data

Flujo habitual de una petición:

Cliente HTTP
    ↓
Filtros de seguridad / JWT
    ↓
Controller (ezo-api)
    ↓
Service (core)
    ↓
Repository (data)
    ↓
Entidad JPA / PostgreSQL
```

| Módulo | Responsabilidad | Qué ubicar aquí al replicarlo |
| --- | --- | --- |
| `data` | Modelo persistente y acceso a datos; también contiene los DTOs compartidos. | Entidades, repositorios, identificadores compuestos, DTOs y enums. |
| `core` | Operaciones y reglas del negocio. | Servicios, transacciones, conversiones a DTO, excepciones, clientes externos y correo. |
| `ezo-api` | Entrada HTTP y configuración de la aplicación ejecutable. | Controladores, arranque, seguridad, configuración web y Quartz. |

`ezo-api` accede también a clases de `data` a través de la dependencia transitiva de `core`. El código actual tiene algunos accesos directos a repositorios desde clases de arranque y jobs; la cadena Controller → Service → Repository describe el patrón habitual de los endpoints.

Los tres módulos usan el paquete base `edu.upb.ezo`. La clase principal está en ese paquete para que Spring pueda descubrir componentes, entidades y repositorios de los módulos incluidos.

## 4. Organización funcional actual

| Área | Clases o entidades representativas |
| --- | --- |
| Usuarios y autenticación | `Usuario`, `SesionUsuario`, `TokenRecuperacion`, `UsuarioService`, `UserDetailsServiceImpl`, `AuthController`. |
| Catálogo | `Articulo`, `Developer`, `Publisher`, `Coleccion`, `Copia`. |
| Compras y pagos | `Factura`, `DetalleFactura`, `FacturaCopia`, `FacturaMetodo`, `MetodoPago`, `DatosFactura`, `PagoService`. |
| Intercambios | `Intercambio`, `DetalleIntercambio`, `IntercambioService`. |
| Listas de deseos | `Wishlist`, `WishlistArticulo`. |
| Comunicación | `Comentario`, `Mensaje`, `EmailService`. |
| Datos de referencia | `Pais`. |
| Integraciones | `StereumApi`, modelos en `implementation` y `service/integracion`. |
| Tareas y ejercicios | `job`, `quartz`, `ExamenController`, `ExamenService`. |

La mayoría de los controladores se publica bajo `/api/v1`. Por ejemplo, `ArticuloController` usa `/api/v1/articulos`. También existe `/api/v2/examen`.

## 5. Patrón para agregar una funcionalidad

Para una funcionalidad nueva, por ejemplo `Producto`, reproducir esta distribución:

```text
data/src/main/java/<paquete-base>/repository/
├── entity/Producto.java
├── repos/ProductoRepository.java
└── dto/
    ├── request/ProductoRequestDto.java
    └── response/ProductoResponseDto.java

core/src/main/java/<paquete-base>/service/
└── ProductoService.java

<nombre>-api/src/main/java/<paquete-base>/controller/
└── ProductoController.java
```

1. **Entidad:** declarar `@Entity`, `@Table`, identificador, columnas y relaciones. En `Articulo` se usa un identificador `UUID` generado por Hibernate.
2. **Repositorio:** extender `JpaRepository<Producto, UUID>` y agregar consultas derivadas o `@Query` según sea necesario.
3. **DTO de entrada:** definir los campos aceptados y sus restricciones. Para activar la validación de una entrada HTTP, usar `@Valid` junto con `@RequestBody` en el controlador correspondiente.
4. **DTO de salida:** definir los datos que devolverá la API. Hay respuestas del proyecto que usan nombres JSON en `snake_case`.
5. **Servicio:** declarar `@Service`, inyectar repositorios, aplicar reglas y delimitar transacciones con `@Transactional`. El proyecto realiza conversiones entre entidades y DTOs dentro de servicios.
6. **Controlador:** declarar `@RestController` y `@RequestMapping`, recibir parámetros y delegar al servicio. El proyecto utiliza `ResponseEntity` y paginación con `Page` / `Pageable`.
7. **Seguridad:** ajustar las rutas públicas y las restricciones de acceso cuando la funcionalidad lo requiera.

Ejemplo real para consultar artículos:

```text
GET /api/v1/articulos
  → ArticuloController.getArticulos(...)
  → ArticuloService.getArticulos(...)
  → ArticuloRepository.findAllPage(...)
  → Page<Articulo>
  → conversión en el servicio
  → Page<ArticuloResponseDto>
```

Este es el patrón para respuestas con DTO. Algunos endpoints actuales devuelven entidades directamente, como la consulta de un artículo por ID.

## 6. Configuración de Maven para replicarlo

En el nuevo proyecto, crear un POM raíz con `packaging` de tipo `pom` y los módulos:

```xml
<!-- Fragmento del POM raíz; no es un POM completo. -->
<groupId>com.miempresa</groupId>
<artifactId>mi-proyecto</artifactId>
<version>0.0.1-SNAPSHOT</version>
<packaging>pom</packaging>

<properties>
    <java.version>21</java.version>
</properties>

<modules>
    <module>data</module>
    <module>core</module>
    <module>mi-proyecto-api</module>
</modules>
```

El POM raíz actual hereda de `spring-boot-starter-parent`. Cada POM de módulo debe heredar del POM raíz y declarar su propio `artifactId`.

Dependencias internas necesarias:

```xml
<!-- En core/pom.xml, dentro de dependencies. -->
<dependency>
    <groupId>com.miempresa</groupId>
    <artifactId>data</artifactId>
    <version>${project.version}</version>
</dependency>

<!-- En mi-proyecto-api/pom.xml, dentro de dependencies. -->
<dependency>
    <groupId>com.miempresa</groupId>
    <artifactId>core</artifactId>
    <version>${project.version}</version>
</dependency>
```

Distribución de dependencias externas en los POM actuales:

| POM | Dependencias principales |
| --- | --- |
| Raíz | Web MVC, Lombok y dotenv-java; se heredan en los módulos. |
| `data` | Data JPA, PostgreSQL con alcance `runtime`, Validation y Security Core con alcance `provided`. |
| `core` | `data`, correo, Thymeleaf, JSON; JPA, PostgreSQL y Security Core declarados con alcance `provided`. |
| `ezo-api` | `core`, Security, Actuator, Cache/Caffeine, JJWT, Quartz, Springdoc y dependencias de pruebas. |

El plugin `spring-boot-maven-plugin` se configura en el módulo API para generar el JAR ejecutable con `repackage`. Los módulos `data` y `core` actúan como bibliotecas.

El módulo API tiene perfiles Maven `default` y `prod`. El perfil `prod` excluye `application*.properties`, `*.env` y `logback.xml` de los recursos empaquetados. Si se reproduce ese perfil, hay que suministrar la configuración externamente. Los perfiles Maven y los perfiles Spring son mecanismos distintos.

## 7. Configuración local y servicios

Docker Compose levanta únicamente PostgreSQL, con un volumen persistente `db_data`. Utiliza estas variables de `.env`:

```dotenv
# Ejemplo para el nuevo proyecto; sustituir los valores.
DB_USER=mi_usuario
DB_PASSWORD=CAMBIAR_PASSWORD
DB_NAME=mi_base
DB_PORT_EXTERNAL=5432
DB_PORT_INTERNAL=5432
```

La aplicación carga `.env` mediante `Dotenv` en `EzoApplication.main()` y copia sus entradas a propiedades del sistema. El archivo `application.properties` debe referenciar las variables que correspondan; Docker Compose y Spring necesitan su propia configuración.

Ejemplo parcial para conectar el nuevo proyecto a la base de datos:

```properties
spring.application.name=mi-proyecto
server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT_EXTERNAL}/${DB_NAME}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver
```

Si la aplicación también se ejecuta en un contenedor de la misma red Compose, el host de PostgreSQL será `db` y se usará su puerto interno.

Además de la conexión, la configuración local actual incluye estos grupos:

| Grupo | Propiedades relevantes |
| --- | --- |
| JPA | `spring.jpa.hibernate.ddl-auto`, `spring.jpa.show-sql`, `spring.jpa.properties.hibernate.dialect`. |
| JWT | `security.jwt.token.secret-key`, `security.jwt.token.expire-length` (minutos). |
| Correo | `mail.host`, `mail.smtp.port`, `mail.smtp.auth`, `mail.smtp.starttls.enable`, `mail.smtp.protocol`, `mail.smtp.username`, `mail.smtp.password`, `mail.smtp.from-mail`, `mail.smtp.mail-noreply`. |
| Integraciones | `stereum.url-base`, `stereum.connect-timeout`, `stereum.read-timeout`, `stereum.api.key`, `stereum.account.id`; también hay propiedades `sistema1.*`. |
| Quartz | `spring.quartz.job-store-type`, `spring.quartz.jdbc.initialize-schema` y opciones de persistencia, cluster e hilos. |
| Caché | `spring.cache.type`, `spring.cache.cache-names`, `spring.cache.caffeine.spec`. |
| Documentación y monitoreo | `springdoc.*`, `management.*`. |
| Ejecutor asíncrono | `async.core-pool-size`, `async.max-pool-size`, `async.queue-capacity`, con valores por defecto en `InjectConfiguration`. |

El ejemplo de conexión es parcial: si se conservan correo, JWT e integraciones, también deben definirse las propiedades que sus clases exigen con `@Value`.

`application.properties` y `.env` están ignorados por Git. Para que otro proyecto pueda reproducir la configuración, crear allí archivos de ejemplo sin credenciales, como `.env.example` y `application.example.properties`.

## 8. Pasos para reproducir la estructura

1. Crear la carpeta raíz, el POM padre, los tres módulos y el Maven Wrapper.
2. Cambiar `edu.upb` por el nuevo `groupId`, `ezo` por el nuevo artefacto raíz y `ezo-api` por el nombre de la nueva API.
3. Cambiar `edu.upb.ezo` por el paquete base elegido en directorios, declaraciones `package`, imports y referencias de configuración.
4. Mantener el paquete de la clase principal por encima de los paquetes de los tres módulos para conservar el descubrimiento de Spring.
5. Configurar las dependencias `API → core → data` y el plugin de empaquetado en la API.
6. Crear entidades, DTOs y repositorios del nuevo dominio en `data`.
7. Implementar servicios y reglas del nuevo dominio en `core`.
8. Crear controladores y configurar seguridad en el módulo API.
9. Adaptar Docker Compose, `.env` y la configuración de Spring a la nueva base de datos y servicios.
10. Incorporar correo, integraciones, Quartz y caché según las necesidades del nuevo proyecto.
11. Agregar pruebas propias bajo `src/test/java` en los módulos que correspondan.
12. Compilar desde la raíz y arrancar el JAR de la API con la configuración local disponible.

Comandos de referencia para este repositorio, ejecutados desde la raíz:

```bash
# Levantar la base de datos.
docker compose up -d db

# Compilar los módulos y ejecutar las pruebas que existan.
./mvnw clean verify

# Ejecutar la API empaquetada.
java -jar ezo-api/target/ezo-api-0.0.1-SNAPSHOT.jar
```

En el proyecto nuevo, sustituir la ruta y el nombre del JAR por los de su módulo API. En Windows usar `mvnw.cmd` para los comandos Maven. Estos comandos se documentan como referencia; no se ejecutaron para elaborar este archivo.

## 9. Particularidades al trasladar esta base

- **Arranque:** `DataInitializer` inserta usuarios y artículos cuando las tablas correspondientes están vacías y registra un job. `EzoApplication.run()` intenta eliminar una restricción concreta de la tabla `usuarios`. Son acciones específicas de EZO que deben adaptarse antes de reutilizar esas clases.
- **Jobs:** conservar la infraestructura de Quartz solo si se necesita. Revisar el comportamiento de los trabajos: sus nombres no describen necesariamente lo que ejecutan.
- **Plantillas de archetype:** `META-INF/maven/archetype.xml` y `archetype-resources` no son necesarios para reproducir la arquitectura de módulos; son pertinentes si se quiere mantener una plantilla Maven.
- **Archivos auxiliares:** `quartz/AAA.java` está vacío y `implementation/test_stereum.py` es un script auxiliar, no una prueba Maven.
- **Versiones:** el POM API fija Actuator en `4.0.4` mientras el padre usa `4.0.6`; también fija Springdoc en `2.7.0`. Revisar las versiones explícitas y su compatibilidad al preparar la nueva base.
- **Seguridad:** adaptar las rutas públicas, los roles, la configuración CORS y la clave JWT a la nueva aplicación.
- **Alcance:** el repositorio contiene un backend. No hay un módulo frontend en esta estructura.
