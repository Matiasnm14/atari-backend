CREATE TYPE estado_habilitacion AS ENUM ('pendiente', 'habilitado', 'no_habilitado');
CREATE TYPE estado_reserva AS ENUM ('confirmada', 'cancelada');
CREATE TYPE periodo_cupo AS ENUM ('dia', 'semana', 'mes');
CREATE TYPE accion_reserva AS ENUM ('confirmacion', 'modificacion', 'cancelacion');

CREATE TABLE usuarios_universitarios (
    id uuid PRIMARY KEY,
    codigo_universitario varchar(40) NOT NULL UNIQUE,
    nombre_completo varchar(160),
    es_gestor boolean NOT NULL DEFAULT false,
    activo boolean NOT NULL DEFAULT true,
    CONSTRAINT codigo_universitario_no_vacio CHECK (length(trim(codigo_universitario)) > 0)
);

CREATE TABLE perfiles_estudiante (
    usuario_id uuid PRIMARY KEY REFERENCES usuarios_universitarios (id),
    habilitacion estado_habilitacion NOT NULL DEFAULT 'pendiente',
    verificado_en timestamptz,
    CONSTRAINT habilitacion_verificada CHECK (habilitacion = 'pendiente' OR verificado_en IS NOT NULL)
);

CREATE TABLE salas (
    id uuid PRIMARY KEY,
    codigo varchar(30) NOT NULL UNIQUE,
    nombre varchar(120) NOT NULL,
    ubicacion varchar(160) NOT NULL,
    capacidad integer NOT NULL,
    habilitada boolean NOT NULL DEFAULT true,
    CONSTRAINT sala_capacidad_positiva CHECK (capacidad > 0)
);

CREATE TABLE equipamientos (
    id uuid PRIMARY KEY,
    nombre varchar(100) NOT NULL UNIQUE
);

CREATE TABLE salas_equipamientos (
    sala_id uuid REFERENCES salas (id),
    equipamiento_id uuid REFERENCES equipamientos (id),
    cantidad integer NOT NULL DEFAULT 1,
    PRIMARY KEY (sala_id, equipamiento_id),
    CONSTRAINT equipamiento_cantidad_positiva CHECK (cantidad > 0)
);

CREATE TABLE horarios_sala (
    id uuid PRIMARY KEY,
    sala_id uuid NOT NULL REFERENCES salas (id),
    dia_semana smallint NOT NULL,
    abre time NOT NULL,
    cierra time NOT NULL,
    UNIQUE (sala_id, dia_semana, abre, cierra),
    CONSTRAINT horario_dia_valido CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT horario_intervalo_valido CHECK (abre < cierra)
);

CREATE TABLE cierres_sala (
    id uuid PRIMARY KEY,
    sala_id uuid NOT NULL REFERENCES salas (id),
    inicio timestamptz NOT NULL,
    fin timestamptz NOT NULL,
    motivo varchar(250) NOT NULL,
    registrado_por uuid NOT NULL REFERENCES usuarios_universitarios (id),
    registrado_en timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT cierre_intervalo_valido CHECK (inicio < fin)
);

CREATE INDEX cierres_sala_sala_inicio_idx ON cierres_sala (sala_id, inicio);

CREATE TABLE politicas_reserva (
    id uuid PRIMARY KEY,
    vigente_desde timestamptz NOT NULL UNIQUE,
    duracion_max_min integer,
    anticipacion_minima_min integer,
    anticipacion_maxima_min integer,
    max_reservas_simultaneas integer,
    max_reservas_por_periodo integer,
    periodo periodo_cupo,
    plazo_cancelacion_min integer,
    plazo_modificacion_min integer,
    publicado_por uuid NOT NULL REFERENCES usuarios_universitarios (id),
    publicado_en timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT politica_sin_retroactividad CHECK (vigente_desde >= publicado_en),
    CONSTRAINT politica_topes_positivos CHECK (
        duracion_max_min > 0 AND max_reservas_simultaneas > 0 AND max_reservas_por_periodo > 0
    ),
    CONSTRAINT politica_plazos_validos CHECK (
        anticipacion_minima_min >= 0 AND anticipacion_maxima_min >= 0
        AND plazo_cancelacion_min >= 0 AND plazo_modificacion_min >= 0
    ),
    CONSTRAINT politica_anticipacion_ordenada CHECK (anticipacion_maxima_min >= anticipacion_minima_min),
    CONSTRAINT politica_cupo_con_periodo CHECK ((max_reservas_por_periodo IS NULL) = (periodo IS NULL))
);

CREATE TABLE reservas (
    id uuid PRIMARY KEY,
    codigo_constancia uuid NOT NULL UNIQUE,
    estudiante_id uuid NOT NULL REFERENCES perfiles_estudiante (usuario_id),
    sala_id uuid NOT NULL REFERENCES salas (id),
    politica_reserva_id uuid NOT NULL REFERENCES politicas_reserva (id),
    inicio timestamptz NOT NULL,
    fin timestamptz NOT NULL,
    estado estado_reserva NOT NULL DEFAULT 'confirmada',
    confirmada_en timestamptz NOT NULL DEFAULT now(),
    cancelada_en timestamptz,
    CONSTRAINT reserva_intervalo_valido CHECK (inicio < fin),
    CONSTRAINT reserva_cancelacion_consistente CHECK ((estado = 'cancelada') = (cancelada_en IS NOT NULL)),
    CONSTRAINT reserva_cancelacion_cronologica CHECK (cancelada_en >= confirmada_en)
);

CREATE INDEX reservas_sala_estado_inicio_idx ON reservas (sala_id, estado, inicio);
CREATE INDEX reservas_estudiante_estado_inicio_idx ON reservas (estudiante_id, estado, inicio);
CREATE INDEX reservas_inicio_estado_idx ON reservas (inicio, estado);

CREATE TABLE historial_reserva (
    id uuid PRIMARY KEY,
    reserva_id uuid NOT NULL REFERENCES reservas (id),
    actor_id uuid NOT NULL REFERENCES usuarios_universitarios (id),
    accion accion_reserva NOT NULL,
    fecha timestamptz NOT NULL DEFAULT now(),
    motivo varchar(250),
    antes jsonb,
    despues jsonb NOT NULL
);

CREATE INDEX historial_reserva_reserva_fecha_id_idx ON historial_reserva (reserva_id, fecha, id);

CREATE TABLE incidencias_tecnicas (
    id uuid PRIMARY KEY,
    codigo_correlacion uuid NOT NULL,
    reserva_id uuid REFERENCES reservas (id),
    operacion varchar(50) NOT NULL,
    codigo_error varchar(50) NOT NULL,
    detalle_seguro varchar(500),
    ocurrida_en timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX incidencias_tecnicas_correlacion_idx ON incidencias_tecnicas (codigo_correlacion);
CREATE INDEX incidencias_tecnicas_ocurrida_en_idx ON incidencias_tecnicas (ocurrida_en);

CREATE TABLE suspensiones_estudiante (
    id uuid PRIMARY KEY,
    estudiante_id uuid NOT NULL REFERENCES perfiles_estudiante (usuario_id),
    aplicada_por uuid NOT NULL REFERENCES usuarios_universitarios (id),
    registrada_en timestamptz NOT NULL DEFAULT now(),
    motivo varchar(250) NOT NULL,
    inicio timestamptz NOT NULL,
    fin timestamptz NOT NULL,
    levantada_en timestamptz,
    levantada_por uuid REFERENCES usuarios_universitarios (id),
    motivo_levantamiento varchar(250),
    CONSTRAINT suspension_intervalo_valido CHECK (inicio < fin),
    CONSTRAINT suspension_levantamiento_cronologico CHECK (levantada_en >= registrada_en),
    CONSTRAINT suspension_levantamiento_completo CHECK (
        (levantada_en IS NULL) = (levantada_por IS NULL)
        AND (levantada_en IS NULL) = (motivo_levantamiento IS NULL)
    )
);

CREATE INDEX suspensiones_estudiante_inicio_idx ON suspensiones_estudiante (estudiante_id, inicio);
