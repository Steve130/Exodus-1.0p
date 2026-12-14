-- Ejecutar después de preparar_acceso.sql en la base de datos de prueba.
USE exodus_1_0;
SET @consulta = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'Usuario'
            AND COLUMN_NAME = 'version_acceso'),
    'SELECT ''La columna version_acceso ya existe'' AS mensaje',
    'ALTER TABLE Usuario ADD COLUMN version_acceso BIGINT NOT NULL DEFAULT 0'
);
PREPARE sentencia FROM @consulta;
EXECUTE sentencia;
DEALLOCATE PREPARE sentencia;
SELECT id_usuario, nombre, activo, version_acceso FROM Usuario;
