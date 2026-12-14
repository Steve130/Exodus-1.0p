-- Ejecutar después de preparar_usuarios.sql, en la base de datos de prueba.
USE exodus_1_0;

-- Se guardan los intentos y el bloqueo para que no se pierdan al reiniciar Exodus.
SET @consulta = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'Usuario'
            AND COLUMN_NAME = 'intentos_fallidos'),
    'SELECT ''La columna intentos_fallidos ya existe'' AS mensaje',
    'ALTER TABLE Usuario ADD COLUMN intentos_fallidos INT NOT NULL DEFAULT 0'
);
PREPARE sentencia FROM @consulta;
EXECUTE sentencia;
DEALLOCATE PREPARE sentencia;

SET @consulta = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'Usuario'
            AND COLUMN_NAME = 'bloqueado_hasta'),
    'SELECT ''La columna bloqueado_hasta ya existe'' AS mensaje',
    'ALTER TABLE Usuario ADD COLUMN bloqueado_hasta DATETIME NULL'
);
PREPARE sentencia FROM @consulta;
EXECUTE sentencia;
DEALLOCATE PREPARE sentencia;

SELECT id_usuario, nombre, activo, intentos_fallidos, bloqueado_hasta
FROM Usuario;
