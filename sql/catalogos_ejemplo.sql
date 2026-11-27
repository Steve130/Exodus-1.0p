-- Ejecutar solo si se desean agregar catálogos ficticios para el menú.
USE exodus_1_0;
INSERT INTO Categoria (nombre)
SELECT 'Papelería' WHERE NOT EXISTS (SELECT 1 FROM Categoria WHERE nombre = 'Papelería');
INSERT INTO Proveedor (nombre)
SELECT 'Proveedor de ejemplo' WHERE NOT EXISTS (SELECT 1 FROM Proveedor WHERE nombre = 'Proveedor de ejemplo');
SELECT id_categoria, nombre FROM Categoria;
SELECT id_proveedor, nombre FROM Proveedor;
