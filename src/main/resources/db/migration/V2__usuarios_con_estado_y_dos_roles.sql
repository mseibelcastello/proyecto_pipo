-- Los usuarios pasan a tener un estado (PENDIENTE hasta que un administrador los acepta) y los roles
-- quedan en dos: ADMIN y USUARIO. DUENIO y COCINA, que no se usaban, pasan a USUARIO.
-- SQLite no puede cambiar un CHECK con ALTER TABLE: se arma la tabla nueva y se copian los datos.
CREATE TABLE usuario_nueva (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(255) NOT NULL CHECK (rol IN ('ADMIN', 'USUARIO')),
    estado VARCHAR(255) NOT NULL CHECK (estado IN ('PENDIENTE', 'ACTIVO'))
);

-- Los usuarios que ya existían pueden seguir entrando: quedan ACTIVOS.
INSERT INTO usuario_nueva (id, username, password_hash, rol, estado)
SELECT id, username, password_hash, CASE rol WHEN 'ADMIN' THEN 'ADMIN' ELSE 'USUARIO' END, 'ACTIVO'
FROM usuario;

DROP TABLE usuario;
ALTER TABLE usuario_nueva RENAME TO usuario;
