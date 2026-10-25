CREATE TABLE producto (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre VARCHAR(100) NOT NULL,
    precio NUMERIC(12,2) NOT NULL,
    tipo VARCHAR(255) NOT NULL CHECK (tipo IN ('PIZZA', 'EMPANADA'))
);

CREATE TABLE usuario (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(255) NOT NULL CHECK (rol IN ('ADMIN', 'DUENIO', 'COCINA'))
);

CREATE TABLE stock_diario (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    producto_id BIGINT NOT NULL REFERENCES producto (id),
    fecha DATE NOT NULL,
    cantidad_inicial INTEGER NOT NULL,
    cantidad_disponible INTEGER NOT NULL,
    UNIQUE (producto_id, fecha)
);
