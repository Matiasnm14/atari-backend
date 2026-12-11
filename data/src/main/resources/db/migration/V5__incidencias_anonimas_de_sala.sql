CREATE TABLE incidencias_sala (
    id uuid PRIMARY KEY,
    sala_id uuid NOT NULL REFERENCES salas (id),
    reserva_id uuid REFERENCES reservas (id),
    tipo varchar(16) NOT NULL CHECK (tipo IN ('mal_uso', 'desuso')),
    detalle varchar(500),
    registrada_en timestamptz NOT NULL,
    estado varchar(16) NOT NULL CHECK (estado IN ('pendiente', 'confirmada', 'descartada')),
    revisada_en timestamptz,
    revisada_por uuid REFERENCES usuarios_universitarios (id),
    motivo_revision varchar(500),
    suspension_id uuid UNIQUE REFERENCES suspensiones_estudiante (id),
    CONSTRAINT incidencia_desuso_con_reserva CHECK (tipo <> 'desuso' OR reserva_id IS NOT NULL),
    CONSTRAINT incidencia_revision_completa CHECK (
        (estado = 'pendiente' AND revisada_en IS NULL AND revisada_por IS NULL AND motivo_revision IS NULL)
        OR (estado <> 'pendiente' AND revisada_en IS NOT NULL AND revisada_por IS NOT NULL AND motivo_revision IS NOT NULL)
    ),
    CONSTRAINT incidencia_suspension_confirmada CHECK (suspension_id IS NULL OR (estado = 'confirmada' AND reserva_id IS NOT NULL))
);

CREATE INDEX incidencias_sala_estado_fecha_idx ON incidencias_sala (estado, registrada_en DESC);
