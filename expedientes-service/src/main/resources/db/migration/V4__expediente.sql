-- Lo que se escribe al tramitar

CREATE TABLE expediente (
  id                       uuid        PRIMARY KEY DEFAULT uuidv7(),
  numero                   text        NOT NULL UNIQUE,
  procedimiento_version_id uuid        NOT NULL REFERENCES procedimiento_version,
  fase_actual_id           uuid        NOT NULL,
  version                  integer     NOT NULL,
  creado_por               text        NOT NULL,
  creado_en                timestamptz NOT NULL,
  actualizado_por          text        NOT NULL,
  actualizado_en           timestamptz NOT NULL,
  -- La fase actual es de la versión con la que se creó el expediente
  FOREIGN KEY (fase_actual_id, procedimiento_version_id)
    REFERENCES fase (id, procedimiento_version_id)
);

CREATE INDEX ON expediente (fase_actual_id);

CREATE TABLE interesado (
  id            uuid    PRIMARY KEY DEFAULT uuidv7(),
  expediente_id uuid    NOT NULL UNIQUE REFERENCES expediente,
  nif           text    NOT NULL,
  nombre        text    NOT NULL,
  apellidos     text    NOT NULL,
  sexo          text    NOT NULL CHECK (sexo IN ('HOMBRE', 'MUJER')),
  provincia_id  uuid    NOT NULL REFERENCES provincia,
  municipio     text    NOT NULL,
  codigo_postal char(5) NOT NULL,
  calle         text    NOT NULL,
  numero        text    NOT NULL,
  piso          text,
  letra         text,
  email         text    NOT NULL,
  telefono      text
);

CREATE INDEX ON interesado (nif);
CREATE INDEX ON interesado (apellidos);

CREATE TABLE expediente_fase (
  id            uuid        PRIMARY KEY DEFAULT uuidv7(),
  expediente_id uuid        NOT NULL REFERENCES expediente,
  fase_id       uuid        NOT NULL REFERENCES fase,
  datos         jsonb       NOT NULL,
  entrada_en    timestamptz NOT NULL,
  cerrada_en    timestamptz,
  cerrada_por   text,
  UNIQUE (expediente_id, fase_id)
);

CREATE TABLE documento (
  id                  uuid        PRIMARY KEY DEFAULT uuidv7(),
  expediente_fase_id  uuid        NOT NULL REFERENCES expediente_fase,
  tipo_documento_id   uuid        NOT NULL REFERENCES tipo_documento,
  nombre_original     text        NOT NULL,
  tipo_mime           text        NOT NULL,
  tamano_bytes        bigint      NOT NULL,
  sha256              char(64)    NOT NULL,
  ruta_almacenamiento text        NOT NULL,
  subido_por          text        NOT NULL,
  subido_en           timestamptz NOT NULL
);

CREATE INDEX ON documento (expediente_fase_id);

GRANT SELECT, INSERT, UPDATE ON expediente, interesado, expediente_fase TO expedientes;
-- Los documentos no se cambian ni se borran
GRANT SELECT, INSERT ON documento TO expedientes;
