-- Marca como eliminados los perfiles de estudiantes con cuenta inactiva.
-- Conserva compras, saldos, clases y calificaciones para historial.
UPDATE ESTUDIANTES e
JOIN USUARIOS u ON u.id = e.usuario_id
SET e.eliminado_en = UTC_TIMESTAMP(6)
WHERE u.estado = 'inactivo'
  AND e.eliminado_en IS NULL;
