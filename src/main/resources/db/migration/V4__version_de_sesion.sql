-- Versión de sesión: va dentro del JWT y se compara con esta columna en cada petición. Subirla cierra todas las
-- sesiones abiertas del usuario (logout, cambio de clave, cambio de rol).
ALTER TABLE usuario ADD COLUMN version_sesion INTEGER NOT NULL DEFAULT 0;
