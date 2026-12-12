-- Ejecutar en la base de datos de prueba de Exodus.
USE exodus_1_0;

-- Se guarda el proveedor de cada entrada sin cambiar los movimientos anteriores.
SET @consulta = IF(
    EXISTS (SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'MovimientoInventario'
            AND COLUMN_NAME = 'id_proveedor'),
    'SELECT ''La columna id_proveedor ya existe'' AS mensaje',
    'ALTER TABLE MovimientoInventario ADD COLUMN id_proveedor BIGINT NULL,
     ADD CONSTRAINT fk_movimiento_proveedor FOREIGN KEY (id_proveedor)
     REFERENCES Proveedor (id_proveedor) ON DELETE RESTRICT ON UPDATE RESTRICT'
);
PREPARE sentencia FROM @consulta;
EXECUTE sentencia;
DEALLOCATE PREPARE sentencia;

-- Usuario ficticio para las pruebas locales mientras no exista el inicio de sesión.
INSERT INTO Rol (nombre)
SELECT 'Demostración local'
WHERE NOT EXISTS (SELECT 1 FROM Rol WHERE nombre = 'Demostración local');

INSERT INTO Usuario (nombre, correo, clave_hash, activo, id_rol)
SELECT 'Usuario de demostración', 'movimientos@exodus.example.invalid', '!SIN_ACCESO!', TRUE, id_rol
FROM Rol WHERE nombre = 'Demostración local'
AND NOT EXISTS (SELECT 1 FROM Usuario WHERE correo = 'movimientos@exodus.example.invalid');

SELECT id_usuario, nombre, activo FROM Usuario WHERE correo = 'movimientos@exodus.example.invalid';
