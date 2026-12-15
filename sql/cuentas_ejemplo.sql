-- Ejecutar solo en una base de datos de prueba, después de preparar_sesiones.sql.
USE exodus_1_0;
SET NAMES utf8mb4;

START TRANSACTION;

-- Se agregan las cuentas de ejemplo sin modificar las que ya existen.
INSERT INTO Usuario (nombre, correo, clave_hash, id_rol, activo)
SELECT nuevos.nombre, nuevos.correo, nuevos.clave_hash, r.id_rol, TRUE
FROM (
    SELECT 'Administrador de prueba' AS nombre, 'admin@example.com' AS correo,
           '$2y$12$EvB41owj5Xzu6o6OmZ69VOmMy6woqDrfYc5f38C9F/Vb7npGl2.AW' AS clave_hash, 'Administrador del sistema' AS rol
    UNION ALL SELECT 'Personal de prueba' AS nombre, 'personal@example.com' AS correo,
           '$2y$12$tWzc01UwrpxxZQxLGzfJ0OesiLVbZTNM5vqdQwXbqEOk/EESMsqOO' AS clave_hash, 'Personal administrativo' AS rol
    UNION ALL SELECT 'Supervisor de prueba' AS nombre, 'supervisor@example.com' AS correo,
           '$2y$12$93OsBlKXP3WaLVMmVwbeXuVRCistvzZTCdIgp4QSCiqP8AsbxZQfq' AS clave_hash, 'Supervisor de bodega' AS rol
    UNION ALL SELECT 'Gerente de prueba' AS nombre, 'logistica@example.com' AS correo,
           '$2y$12$rXg989sbR/GntNOpCcQzPucto485L42r2a/V9wGswjsn9oOmEKINm' AS clave_hash, 'Gerente de logística' AS rol
    UNION ALL SELECT 'Administrador de base de datos de prueba' AS nombre, 'bd@example.com' AS correo,
           '$2y$12$yedi4T//Ty4Ty183D6ciDOPXaAzgZuUj.qqFe4rECdo2KtRc260bK' AS clave_hash, 'Administrador de base de datos' AS rol
) AS nuevos
JOIN Rol r ON r.nombre = nuevos.rol
WHERE NOT EXISTS (SELECT 1 FROM Usuario u WHERE u.correo = nuevos.correo);

COMMIT;

SELECT u.correo, r.nombre AS rol, u.activo
FROM Usuario u JOIN Rol r ON r.id_rol = u.id_rol
WHERE u.correo IN ('admin@example.com', 'personal@example.com', 'supervisor@example.com', 'logistica@example.com', 'bd@example.com')
ORDER BY u.correo;
