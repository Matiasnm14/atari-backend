CREATE TABLE credenciales_demo (
    usuario_id uuid PRIMARY KEY REFERENCES usuarios_universitarios (id) ON DELETE CASCADE,
    hash_contrasena varchar(255) NOT NULL
);
