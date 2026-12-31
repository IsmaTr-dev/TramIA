CREATE TABLE evento_auditoria (
  id            uuid        PRIMARY KEY DEFAULT uuidv7(),
  expediente_id uuid        NOT NULL REFERENCES expediente,
  usuario       text        NOT NULL,
  origen        text        NOT NULL CHECK (origen IN ('MANUAL', 'ASISTENTE')),
  accion        text        NOT NULL,
  antes         jsonb,
  despues       jsonb,
  aprobacion_id uuid,
  creado_en     timestamptz NOT NULL
);

CREATE INDEX ON evento_auditoria (expediente_id);

CREATE TABLE contador_expediente (
  procedimiento_id uuid    NOT NULL REFERENCES procedimiento,
  anio             integer NOT NULL,
  ultimo           integer NOT NULL,
  PRIMARY KEY (procedimiento_id, anio)
);

CREATE TABLE clave_idempotencia (
  id            uuid        PRIMARY KEY DEFAULT uuidv7(),
  usuario       text        NOT NULL,
  clave         text        NOT NULL,
  operacion     text        NOT NULL,
  huella        char(64)    NOT NULL,
  expediente_id uuid        NOT NULL REFERENCES expediente,
  respuesta     jsonb       NOT NULL,
  creado_en     timestamptz NOT NULL,
  UNIQUE (usuario, clave)
);

-- La auditoría es de solo inserción: la aplicación no puede modificarla ni borrarla
GRANT SELECT, INSERT ON evento_auditoria TO expedientes;
GRANT SELECT, INSERT, UPDATE ON contador_expediente TO expedientes;
GRANT SELECT, INSERT ON clave_idempotencia TO expedientes;
