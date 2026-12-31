-- Definición de los procedimientos. La aplicación solo la lee; una versión publicada no se modifica.

CREATE TABLE procedimiento (
  id     uuid PRIMARY KEY DEFAULT uuidv7(),
  codigo text NOT NULL UNIQUE,
  nombre text NOT NULL
);

CREATE TABLE procedimiento_version (
  id               uuid        PRIMARY KEY DEFAULT uuidv7(),
  procedimiento_id uuid        NOT NULL REFERENCES procedimiento,
  numero           integer     NOT NULL,
  publicada_en     timestamptz NOT NULL DEFAULT now(),
  UNIQUE (procedimiento_id, numero)
);

CREATE TABLE fase (
  id                       uuid    PRIMARY KEY DEFAULT uuidv7(),
  procedimiento_version_id uuid    NOT NULL REFERENCES procedimiento_version,
  codigo                   text    NOT NULL,
  nombre                   text    NOT NULL,
  orden                    integer NOT NULL,
  formulario_schema        jsonb,
  UNIQUE (procedimiento_version_id, codigo),
  UNIQUE (procedimiento_version_id, orden),
  -- Para que un expediente no pueda apuntar a una fase de otra versión
  UNIQUE (id, procedimiento_version_id)
);

CREATE TABLE transicion (
  id               uuid    PRIMARY KEY DEFAULT uuidv7(),
  fase_origen_id   uuid    NOT NULL REFERENCES fase,
  fase_destino_id  uuid    NOT NULL REFERENCES fase,
  exige_formulario boolean NOT NULL,
  UNIQUE (fase_origen_id, fase_destino_id),
  UNIQUE (id, fase_origen_id)
);

CREATE TABLE tipo_documento (
  id     uuid PRIMARY KEY DEFAULT uuidv7(),
  codigo text NOT NULL UNIQUE,
  nombre text NOT NULL
);

CREATE TABLE fase_documento_permitido (
  fase_id           uuid NOT NULL REFERENCES fase,
  tipo_documento_id uuid NOT NULL REFERENCES tipo_documento,
  PRIMARY KEY (fase_id, tipo_documento_id)
);

CREATE TABLE transicion_documento_requerido (
  transicion_id     uuid NOT NULL,
  fase_id           uuid NOT NULL,
  tipo_documento_id uuid NOT NULL,
  PRIMARY KEY (transicion_id, tipo_documento_id),
  -- La fase es la de origen de la transición, y solo se exige lo que esa fase permite
  FOREIGN KEY (transicion_id, fase_id) REFERENCES transicion (id, fase_origen_id),
  FOREIGN KEY (fase_id, tipo_documento_id) REFERENCES fase_documento_permitido
);

CREATE TABLE provincia (
  id     uuid    PRIMARY KEY DEFAULT uuidv7(),
  codigo char(2) NOT NULL UNIQUE,
  nombre text    NOT NULL
);

GRANT SELECT ON
  procedimiento, procedimiento_version, fase, transicion, tipo_documento,
  fase_documento_permitido, transicion_documento_requerido, provincia
TO expedientes;
