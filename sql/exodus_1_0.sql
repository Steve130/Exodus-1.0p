-- Crear base de datos
CREATE DATABASE exodus_1_0 CHARACTER SET utf8mb4;
USE exodus_1_0;

-- Categorias y proveedores
CREATE TABLE Categoria (
    id_categoria BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    PRIMARY KEY (id_categoria)
) ENGINE=InnoDB;

CREATE TABLE Proveedor (
    id_proveedor BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    PRIMARY KEY (id_proveedor)
) ENGINE=InnoDB;

-- Roles y permisos
CREATE TABLE Rol (
    id_rol BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    PRIMARY KEY (id_rol)
) ENGINE=InnoDB;

CREATE TABLE Permiso (
    id_permiso BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    PRIMARY KEY (id_permiso)
) ENGINE=InnoDB;

CREATE TABLE RolPermiso (
    id_rol BIGINT NOT NULL,
    id_permiso BIGINT NOT NULL,
    PRIMARY KEY (id_rol, id_permiso),
    FOREIGN KEY (id_rol) REFERENCES Rol (id_rol)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    FOREIGN KEY (id_permiso) REFERENCES Permiso (id_permiso)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Usuarios
CREATE TABLE Usuario (
    id_usuario BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(120) NOT NULL UNIQUE,
    clave_hash VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    id_rol BIGINT NOT NULL,
    PRIMARY KEY (id_usuario),
    FOREIGN KEY (id_rol) REFERENCES Rol (id_rol)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_usuario_activo CHECK (activo IN (0, 1))
) ENGINE=InnoDB;

-- Productos
CREATE TABLE Producto (
    id_producto BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    precio DECIMAL(12,2) NOT NULL,
    stock_actual INT NOT NULL DEFAULT 0,
    stock_minimo INT NOT NULL DEFAULT 0,
    id_categoria BIGINT NOT NULL,
    id_proveedor BIGINT NOT NULL,
    PRIMARY KEY (id_producto),
    FOREIGN KEY (id_categoria) REFERENCES Categoria (id_categoria)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    FOREIGN KEY (id_proveedor) REFERENCES Proveedor (id_proveedor)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_producto_precio CHECK (precio >= 0),
    CONSTRAINT chk_producto_stock CHECK (stock_actual >= 0),
    CONSTRAINT chk_producto_minimo CHECK (stock_minimo >= 0)
) ENGINE=InnoDB;

-- Movimientos y alertas
CREATE TABLE MovimientoInventario (
    id_movimiento BIGINT NOT NULL AUTO_INCREMENT,
    tipo VARCHAR(10) NOT NULL,
    cantidad INT NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_producto BIGINT NOT NULL,
    id_usuario BIGINT NOT NULL,
    motivo VARCHAR(60) NULL,
    PRIMARY KEY (id_movimiento),
    FOREIGN KEY (id_producto) REFERENCES Producto (id_producto)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    FOREIGN KEY (id_usuario) REFERENCES Usuario (id_usuario)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_movimiento_tipo CHECK (tipo IN ('ENTRADA', 'SALIDA')),
    CONSTRAINT chk_movimiento_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_movimiento_motivo CHECK (tipo <> 'SALIDA' OR
        (motivo IS NOT NULL AND CHAR_LENGTH(TRIM(motivo)) > 0))
) ENGINE=InnoDB;

CREATE TABLE AlertaStock (
    id_alerta BIGINT NOT NULL AUTO_INCREMENT,
    estado VARCHAR(10) NOT NULL DEFAULT 'ACTIVA',
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_producto BIGINT NOT NULL,
    PRIMARY KEY (id_alerta),
    FOREIGN KEY (id_producto) REFERENCES Producto (id_producto)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_alerta_estado CHECK (estado IN ('ACTIVA', 'CERRADA'))
) ENGINE=InnoDB;

-- Bitacora, reportes y respaldos
CREATE TABLE RegistroBitacora (
    id_registro BIGINT NOT NULL AUTO_INCREMENT,
    accion VARCHAR(150) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario BIGINT NOT NULL,
    PRIMARY KEY (id_registro),
    FOREIGN KEY (id_usuario) REFERENCES Usuario (id_usuario)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE Reporte (
    id_reporte BIGINT NOT NULL AUTO_INCREMENT,
    tipo VARCHAR(60) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario BIGINT NOT NULL,
    PRIMARY KEY (id_reporte),
    FOREIGN KEY (id_usuario) REFERENCES Usuario (id_usuario)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE Respaldo (
    id_respaldo BIGINT NOT NULL AUTO_INCREMENT,
    estado VARCHAR(20) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario BIGINT NOT NULL,
    PRIMARY KEY (id_respaldo),
    FOREIGN KEY (id_usuario) REFERENCES Usuario (id_usuario)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

-- Comprobar tablas
SHOW TABLES;

-- Comprobar restricciones
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM information_schema.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'exodus_1_0';

-- Comprobar relaciones
SELECT TABLE_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'exodus_1_0'
AND REFERENCED_TABLE_NAME IS NOT NULL;
