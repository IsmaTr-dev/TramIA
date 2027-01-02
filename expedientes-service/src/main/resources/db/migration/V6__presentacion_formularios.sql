-- Cómo se pintan los formularios. jsonb no conserva el orden de las claves y el esquema no dice
-- qué texto es largo, qué número es un importe ni cómo se llama cada valor de una lista.
-- Modifica la versión 1 ya publicada, y solo por eso se admite: son anotaciones x- que la
-- validación ignora.

UPDATE fase f
SET formulario_schema =
  jsonb_set(jsonb_set(jsonb_set(jsonb_set(f.formulario_schema,
    '{x-orden}',
      '["titulo", "descripcion", "presupuestoTotal", "importeSolicitado", "fechaInicioPrevista"]'),
    '{properties,descripcion,x-control}', '"textarea"'),
    '{properties,presupuestoTotal,x-control}', '"importe"'),
    '{properties,importeSolicitado,x-control}', '"importe"')
FROM procedimiento_version v
JOIN procedimiento p ON p.id = v.procedimiento_id AND p.codigo = 'SUB'
WHERE f.procedimiento_version_id = v.id AND v.numero = 1 AND f.codigo = 'SOLICITUD';

UPDATE fase f
SET formulario_schema =
  jsonb_set(jsonb_set(jsonb_set(f.formulario_schema,
    '{x-orden}', '["puntuacion", "informe", "propuesta"]'),
    '{properties,informe,x-control}', '"textarea"'),
    '{properties,propuesta,x-etiquetas}',
      '{"FAVORABLE": "Favorable", "DESFAVORABLE": "Desfavorable"}')
FROM procedimiento_version v
JOIN procedimiento p ON p.id = v.procedimiento_id AND p.codigo = 'SUB'
WHERE f.procedimiento_version_id = v.id AND v.numero = 1 AND f.codigo = 'VALORACION';

UPDATE fase f
SET formulario_schema =
  jsonb_set(jsonb_set(jsonb_set(jsonb_set(f.formulario_schema,
    '{x-orden}', '["sentido", "importeConcedido", "fecha", "motivacion"]'),
    '{properties,sentido,x-etiquetas}', '{"CONCEDIDA": "Concedida", "DENEGADA": "Denegada"}'),
    '{properties,importeConcedido,x-control}', '"importe"'),
    '{properties,motivacion,x-control}', '"textarea"')
FROM procedimiento_version v
JOIN procedimiento p ON p.id = v.procedimiento_id AND p.codigo = 'SUB'
WHERE f.procedimiento_version_id = v.id AND v.numero = 1 AND f.codigo = 'RESOLUCION';
