# Exodus 1.0 - Módulo de productos

GA7-220501096-AA2-EV01 - Codificación de módulos del software.

## Descripción

Exodus 1.0 es un sistema de gestión de inventarios para pequeñas y medianas empresas. El módulo de productos está desarrollado en Java y utiliza JDBC para conectarse a MySQL. Por ahora, las operaciones se realizan desde un menú de consola.

El módulo permite registrar, consultar, modificar y eliminar productos. Se conserva la base de datos del proyecto, compuesta por 12 tablas. Las existencias iniciales se registran al crear el producto y no se modifican al editar sus datos, ya que las entradas y salidas se manejarán en otro módulo. No se pueden eliminar productos que tengan movimientos o alertas asociados.

## Organización del proyecto

- `exodus.dominio`: clase Producto y validación de sus datos.
- `exodus.aplicacion`: operaciones de gestión de productos.
- `exodus.infraestructura`: conexión con MySQL y consultas SQL mediante JDBC.
- `exodus.presentacion`: menú de opciones de la consola.
- `sql`: script de la base de datos y datos ficticios de ejemplo.
- `src/test/java`: pruebas del modelo y de las operaciones CRUD.

## Estándares de codificación

Los nombres de las clases comienzan con mayúscula, como `Producto` y `MenuInventario`. Las variables y los métodos comienzan con minúscula, como `stockActual` y `registrarProducto`. Los nombres de los paquetes se escriben en minúscula y se utilizan nombres descriptivos en español. El código se organiza en paquetes según su función.

## Requisitos

- Java JDK 21.
- Apache Maven.
- MySQL Server.
- MySQL Workbench y Visual Studio Code (herramientas utilizadas para trabajar con el proyecto).

## Ejecución en Windows

### 1. Preparar la base de datos

Iniciar el servidor MySQL. Desde MySQL Workbench, ejecutar el archivo `sql/exodus_1_0.sql` si la base de datos `exodus_1_0` todavía no existe. Si ya está creada y contiene las 12 tablas, no es necesario ejecutar el script nuevamente.

Para registrar productos desde el menú se necesita al menos una categoría y un proveedor. Si no se tienen, se pueden agregar datos de ejemplo con el archivo `sql/catalogos_ejemplo.sql`.

### 2. Configurar la conexión

Abrir la carpeta del proyecto en Visual Studio Code y abrir una terminal de PowerShell. Ejecutar los siguientes comandos, ajustando el usuario y el puerto de MySQL si es necesario:

```powershell
$env:EXODUS_DB_URL = 'jdbc:mysql://localhost:3306/exodus_1_0'
$env:EXODUS_DB_USER = 'root'
$clave = Read-Host 'Contraseña de MySQL' -AsSecureString
$env:EXODUS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $clave).Password
```

La contraseña solo se configura para la sesión actual de la terminal y no se guarda en el código.

### 3. Compilar el proyecto y configurar la terminal

```powershell
mvn clean test-compile
chcp 65001
[Console]::InputEncoding = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
```

Los últimos tres comandos permiten leer correctamente las tildes y los caracteres especiales en la consola.

### 4. Ejecutar el programa

```powershell
mvn compile exec:java
```

El menú cuenta con las siguientes opciones:

- `1`: Registrar producto.
- `2`: Consultar inventario.
- `3`: Buscar por ID.
- `4`: Modificar producto.
- `5`: Eliminar producto.
- `0`: Salir.

Para realizar las pruebas manuales, utilizar datos ficticios. Usar el ID que muestra el programa al registrar el producto y los ID de categoría y proveedor que aparecen en la consola. Eliminar únicamente los productos creados para las pruebas.

## Pruebas

Después de compilar el proyecto con `mvn clean test-compile`, se pueden realizar las siguientes pruebas:

### Prueba del modelo

Comprueba las validaciones de los datos del producto. No requiere conexión a MySQL.

```powershell
mvn exec:java "-Dexec.mainClass=exodus.PruebaProducto" "-Dexec.classpathScope=test"
```

### Prueba CRUD

Comprueba la conexión con MySQL y las operaciones de registro, consulta, modificación y eliminación. Requiere las variables de conexión configuradas y la base de datos creada.

```powershell
mvn exec:java "-Dexec.mainClass=exodus.PruebaCrud" "-Dexec.classpathScope=test"
```

Al finalizar esta prueba se revierten los cambios realizados en los datos, aunque los contadores de ID automáticos de MySQL pueden avanzar.

Al terminar de utilizar el programa y las pruebas, cerrar la terminal o retirar la contraseña de la variable de entorno y de la variable utilizada para leerla:

```powershell
Remove-Item Env:EXODUS_DB_PASSWORD
Remove-Variable clave
```

## Repositorio

El código y el historial de cambios del proyecto se gestionan con Git y GitHub.

https://github.com/Steve130/Exodus-1.0p
