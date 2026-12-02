ALTER TABLE clientes
    ADD COLUMN IF NOT EXISTS requiere_revision BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_clientes_curp_normalizada
    ON clientes (UPPER(REGEXP_REPLACE(TRIM(curp), '\s', '', 'g')));

CREATE UNIQUE INDEX IF NOT EXISTS uq_clientes_rfc_normalizado
    ON clientes (UPPER(REGEXP_REPLACE(TRIM(rfc), '\s', '', 'g')));

CREATE UNIQUE INDEX IF NOT EXISTS uq_clientes_correo_normalizado
    ON clientes (LOWER(TRIM(correo_electronico)));

CREATE UNIQUE INDEX IF NOT EXISTS uq_clientes_telefono_movil
    ON clientes (lada_movil, telefono_movil);

CREATE TABLE registro_idempotencia (
    idempotency_key VARCHAR(128) PRIMARY KEY,
    request_hash CHAR(64) NOT NULL,
    cliente_id INTEGER NOT NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_registro_idempotencia_cliente
        FOREIGN KEY (cliente_id) REFERENCES clientes (id) ON DELETE CASCADE
);
