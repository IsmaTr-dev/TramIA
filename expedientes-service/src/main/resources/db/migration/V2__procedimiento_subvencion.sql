-- Procedimiento de ejemplo: Solicitud → Valoración → Resolución → Cierre

INSERT INTO procedimiento (codigo, nombre) VALUES ('SUB', 'Subvención');

INSERT INTO procedimiento_version (procedimiento_id, numero)
SELECT id, 1 FROM procedimiento WHERE codigo = 'SUB';

INSERT INTO fase (procedimiento_version_id, codigo, nombre, orden, formulario_schema)
SELECT v.id, f.codigo, f.nombre, f.orden, f.schema::jsonb
FROM procedimiento_version v
JOIN procedimiento p ON p.id = v.procedimiento_id AND p.codigo = 'SUB'
CROSS JOIN (VALUES
  ('SOLICITUD', 'Solicitud', 1, $json$
  {
    "$schema": "https://json-schema.org/draft/2020-12/schema",
    "type": "object",
    "additionalProperties": false,
    "properties": {
      "titulo": {"type": "string", "title": "Título del proyecto", "maxLength": 200},
      "descripcion": {"type": "string", "title": "Descripción", "maxLength": 4000},
      "presupuestoTotal": {"type": "number", "title": "Presupuesto total", "exclusiveMinimum": 0},
      "importeSolicitado": {"type": "number", "title": "Importe solicitado", "exclusiveMinimum": 0},
      "fechaInicioPrevista": {"type": "string", "title": "Fecha de inicio prevista", "format": "date"}
    },
    "required": ["titulo", "descripcion", "presupuestoTotal", "importeSolicitado", "fechaInicioPrevista"]
  }
  $json$),
  ('VALORACION', 'Valoración', 2, $json$
  {
    "$schema": "https://json-schema.org/draft/2020-12/schema",
    "type": "object",
    "additionalProperties": false,
    "properties": {
      "puntuacion": {"type": "integer", "title": "Puntuación", "minimum": 0, "maximum": 100},
      "informe": {"type": "string", "title": "Informe", "maxLength": 4000},
      "propuesta": {"type": "string", "title": "Propuesta", "enum": ["FAVORABLE", "DESFAVORABLE"]}
    },
    "required": ["puntuacion", "informe", "propuesta"]
  }
  $json$),
  ('RESOLUCION', 'Resolución', 3, $json$
  {
    "$schema": "https://json-schema.org/draft/2020-12/schema",
    "type": "object",
    "additionalProperties": false,
    "properties": {
      "sentido": {"type": "string", "title": "Sentido", "enum": ["CONCEDIDA", "DENEGADA"]},
      "importeConcedido": {"type": "number", "title": "Importe concedido", "exclusiveMinimum": 0},
      "fecha": {"type": "string", "title": "Fecha", "format": "date"},
      "motivacion": {"type": "string", "title": "Motivación", "maxLength": 4000}
    },
    "required": ["sentido", "fecha", "motivacion"],
    "allOf": [
      {
        "if": {"properties": {"sentido": {"const": "CONCEDIDA"}}, "required": ["sentido"]},
        "then": {"required": ["importeConcedido"]}
      },
      {
        "if": {"properties": {"sentido": {"const": "DENEGADA"}}, "required": ["sentido"]},
        "then": {"properties": {"importeConcedido": false}}
      }
    ]
  }
  $json$),
  ('CIERRE', 'Cierre', 4, NULL)
) AS f (codigo, nombre, orden, schema);

INSERT INTO tipo_documento (codigo, nombre) VALUES
  ('SOLICITUD_FIRMADA', 'Solicitud firmada'),
  ('MEMORIA_PROYECTO', 'Memoria del proyecto'),
  ('INFORME_VALORACION', 'Informe de valoración'),
  ('RESOLUCION', 'Resolución');

INSERT INTO transicion (fase_origen_id, fase_destino_id, exige_formulario)
SELECT origen.id, destino.id, true
FROM fase origen
JOIN fase destino
  ON destino.procedimiento_version_id = origen.procedimiento_version_id
  AND destino.orden = origen.orden + 1;

INSERT INTO fase_documento_permitido (fase_id, tipo_documento_id)
SELECT f.id, td.id
FROM (VALUES
  ('SOLICITUD', 'SOLICITUD_FIRMADA'),
  ('SOLICITUD', 'MEMORIA_PROYECTO'),
  ('VALORACION', 'INFORME_VALORACION'),
  ('RESOLUCION', 'RESOLUCION')
) AS permitido (fase, tipo)
JOIN fase f ON f.codigo = permitido.fase
JOIN tipo_documento td ON td.codigo = permitido.tipo;

INSERT INTO transicion_documento_requerido (transicion_id, fase_id, tipo_documento_id)
SELECT t.id, f.id, td.id
FROM (VALUES
  ('SOLICITUD', 'SOLICITUD_FIRMADA'),
  ('VALORACION', 'INFORME_VALORACION'),
  ('RESOLUCION', 'RESOLUCION')
) AS exigido (fase, tipo)
JOIN fase f ON f.codigo = exigido.fase
JOIN transicion t ON t.fase_origen_id = f.id
JOIN tipo_documento td ON td.codigo = exigido.tipo;
