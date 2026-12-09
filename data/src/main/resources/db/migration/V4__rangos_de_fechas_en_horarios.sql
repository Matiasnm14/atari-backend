ALTER TABLE horarios_sala
    ALTER COLUMN dia_semana DROP NOT NULL,
    ADD COLUMN fecha_inicio date,
    ADD COLUMN fecha_fin date,
    ADD CONSTRAINT horario_vigencia_valida CHECK (
        (dia_semana IS NOT NULL AND fecha_inicio IS NULL AND fecha_fin IS NULL)
        OR (dia_semana IS NULL AND fecha_inicio IS NOT NULL AND fecha_fin IS NOT NULL AND fecha_inicio <= fecha_fin)
    ),
    ADD CONSTRAINT horario_fechas_unico UNIQUE (sala_id, fecha_inicio, fecha_fin, abre, cierra);
