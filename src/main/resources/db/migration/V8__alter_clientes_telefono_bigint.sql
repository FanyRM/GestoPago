-- Migración V8: Ampliar columnas de teléfono a BIGINT y asegurar columna fecha_actualizacion en cuentas
ALTER TABLE clientes
    ALTER COLUMN telefono_movil TYPE BIGINT;

ALTER TABLE clientes
    ALTER COLUMN telefono_alternativo TYPE BIGINT;

ALTER TABLE cuentas
    ADD COLUMN IF NOT EXISTS fecha_actualizacion TIMESTAMP;

