-- Desactiva las asignaciones que pertenecen a cuentas docentes inactivas.
-- Se ejecuta una vez para alinear datos creados antes de la sincronización.
UPDATE DOCENTE_MATERIA_NIVEL dmn
JOIN DOCENTES d ON d.id = dmn.docente_id
JOIN USUARIOS u ON u.id = d.usuario_id
SET dmn.activo = 0
WHERE u.estado = 'inactivo'
  AND dmn.activo = 1;
