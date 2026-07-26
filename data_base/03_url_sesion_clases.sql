-- Agrega el enlace de videollamada a instalaciones existentes.
USE capv_edu;

SET @url_sesion_existe = (
  SELECT COUNT(*)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'CLASES'
    AND COLUMN_NAME = 'url_sesion'
);

SET @sql_url_sesion = IF(
  @url_sesion_existe = 0,
  'ALTER TABLE CLASES ADD COLUMN url_sesion VARCHAR(2048) NULL AFTER cancelada_por_usuario_id',
  'SELECT 1'
);

PREPARE stmt_url_sesion FROM @sql_url_sesion;
EXECUTE stmt_url_sesion;
DEALLOCATE PREPARE stmt_url_sesion;
