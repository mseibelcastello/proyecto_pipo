-- Los usuarios tienen mail (opcional para los que ya existían) y un estado más: SIN_VERIFICAR, mientras
-- no confirman el mail. SQLite no puede cambiar un CHECK con ALTER TABLE: se arma la tabla nueva y se
-- copian los datos (el UNIQUE de email admite varios NULL).
CREATE TABLE usuario_nueva (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(254) UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(255) NOT NULL CHECK (rol IN ('ADMIN', 'USUARIO')),
    estado VARCHAR(255) NOT NULL CHECK (estado IN ('SIN_VERIFICAR', 'PENDIENTE', 'ACTIVO'))
);

INSERT INTO usuario_nueva (id, username, password_hash, rol, estado)
SELECT id, username, password_hash, rol, estado FROM usuario;

DROP TABLE usuario;
ALTER TABLE usuario_nueva RENAME TO usuario;

-- Links de un solo uso que se mandan por mail (confirmar el mail, cambiar la contraseña).
-- Se guarda el hash del código, nunca el código; vence_en son milisegundos desde 1970.
CREATE TABLE token_usuario (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id BIGINT NOT NULL REFERENCES usuario (id),
    tipo VARCHAR(255) NOT NULL CHECK (tipo IN ('VERIFICACION', 'RECUPERACION')),
    hash VARCHAR(64) NOT NULL UNIQUE,
    vence_en BIGINT NOT NULL
);
