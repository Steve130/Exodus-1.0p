-- Ejecutar en la base de datos de prueba de Exodus.
USE exodus_1_0;
SET NAMES utf8mb4;

START TRANSACTION;

-- Se agregan los roles que se definieron para el proyecto.
INSERT INTO Rol (nombre)
SELECT nuevos.nombre
FROM (
    SELECT 'Administrador del sistema' AS nombre
    UNION ALL SELECT 'Personal administrativo'
    UNION ALL SELECT 'Supervisor de bodega'
    UNION ALL SELECT 'Gerente de logística'
    UNION ALL SELECT 'Administrador de base de datos'
) AS nuevos
WHERE NOT EXISTS (SELECT 1 FROM Rol WHERE Rol.nombre = nuevos.nombre);

-- Cada permiso corresponde a una función del sistema.
INSERT INTO Permiso (nombre)
SELECT nuevos.nombre
FROM (
    SELECT 'CONSULTAR_INVENTARIO' AS nombre
    UNION ALL SELECT 'REGISTRAR_PRODUCTOS'
    UNION ALL SELECT 'EDITAR_PRODUCTOS'
    UNION ALL SELECT 'ELIMINAR_PRODUCTOS'
    UNION ALL SELECT 'REGISTRAR_MOVIMIENTOS'
    UNION ALL SELECT 'CONSULTAR_ALERTAS'
    UNION ALL SELECT 'GESTIONAR_USUARIOS'
    UNION ALL SELECT 'GENERAR_REPORTES'
    UNION ALL SELECT 'GESTIONAR_RESPALDOS'
    UNION ALL SELECT 'CONSULTAR_BITACORA'
) AS nuevos
WHERE NOT EXISTS (SELECT 1 FROM Permiso WHERE Permiso.nombre = nuevos.nombre);

-- Se buscan los ID por nombre para no depender del orden de creación de los roles.
INSERT INTO RolPermiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso
FROM (
    SELECT 'Administrador del sistema' AS rol, 'GESTIONAR_USUARIOS' AS permiso
    UNION ALL SELECT 'Administrador del sistema', 'CONSULTAR_BITACORA'
    UNION ALL SELECT 'Personal administrativo', 'CONSULTAR_INVENTARIO'
    UNION ALL SELECT 'Personal administrativo', 'REGISTRAR_PRODUCTOS'
    UNION ALL SELECT 'Personal administrativo', 'EDITAR_PRODUCTOS'
    UNION ALL SELECT 'Personal administrativo', 'ELIMINAR_PRODUCTOS'
    UNION ALL SELECT 'Personal administrativo', 'REGISTRAR_MOVIMIENTOS'
    UNION ALL SELECT 'Personal administrativo', 'GENERAR_REPORTES'
    UNION ALL SELECT 'Supervisor de bodega', 'CONSULTAR_INVENTARIO'
    UNION ALL SELECT 'Supervisor de bodega', 'REGISTRAR_PRODUCTOS'
    UNION ALL SELECT 'Supervisor de bodega', 'EDITAR_PRODUCTOS'
    UNION ALL SELECT 'Supervisor de bodega', 'REGISTRAR_MOVIMIENTOS'
    UNION ALL SELECT 'Supervisor de bodega', 'CONSULTAR_ALERTAS'
    UNION ALL SELECT 'Gerente de logística', 'CONSULTAR_INVENTARIO'
    UNION ALL SELECT 'Gerente de logística', 'CONSULTAR_ALERTAS'
    UNION ALL SELECT 'Gerente de logística', 'GENERAR_REPORTES'
    UNION ALL SELECT 'Administrador de base de datos', 'GESTIONAR_RESPALDOS'
    UNION ALL SELECT 'Administrador de base de datos', 'CONSULTAR_BITACORA'
) AS asignaciones
JOIN Rol r ON r.nombre = asignaciones.rol
JOIN Permiso p ON p.nombre = asignaciones.permiso
WHERE NOT EXISTS (
    SELECT 1 FROM RolPermiso rp
    WHERE rp.id_rol = r.id_rol AND rp.id_permiso = p.id_permiso
);

-- El usuario de demostración se conserva para el historial y no recibe permisos nuevos.
COMMIT;

SELECT r.nombre AS rol, COUNT(rp.id_permiso) AS permisos
FROM Rol r LEFT JOIN RolPermiso rp ON rp.id_rol = r.id_rol
GROUP BY r.id_rol, r.nombre
ORDER BY r.id_rol;

SELECT r.nombre AS rol, p.nombre AS permiso
FROM RolPermiso rp
JOIN Rol r ON r.id_rol = rp.id_rol
JOIN Permiso p ON p.id_permiso = rp.id_permiso
ORDER BY r.nombre, p.nombre;

SELECT (SELECT COUNT(*) FROM Rol) AS roles,
       (SELECT COUNT(*) FROM Permiso) AS permisos,
       (SELECT COUNT(*) FROM RolPermiso) AS asignaciones,
       (SELECT COUNT(*) FROM Usuario) AS usuarios;
