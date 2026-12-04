# Exodus 1.0 – Módulo de productos

Evidencia GA7-220501096-AA2-EV01. Codificación de módulos del software.

## Alcance

Módulo de productos en Java con conexión JDBC a MySQL. Permite registrar, listar, consultar por ID, modificar y eliminar productos desde un menú de consola. El menú es una forma de comprobar el módulo antes de integrarlo a las interfaces web. Se conserva el esquema exodus_1_0 de doce tablas. El stock inicial se registra al crear el producto y se conserva al editar sus datos. Las entradas y salidas tendrán su propio módulo. MySQL impide eliminar productos que tengan movimientos o alertas asociados.

## Organización

- `exodus.dominio`: clase Producto y validación de sus atributos.
- `exodus.aplicacion`: operaciones del módulo.
- `exodus.infraestructura`: conexión y consultas JDBC parametrizadas.
- `exodus.presentacion`: menú de consola.
- `sql/exodus_1_0.sql`: script original de la base de datos.
- `sql/catalogos_ejemplo.sql`: datos ficticios opcionales de categoría y proveedor.
- `src/test/java`: comprobaciones del modelo y prueba de integración CRUD.

## Ejecución en Windows

1. Tener JDK 21, Maven, MySQL Server y MySQL Workbench. En PowerShell consultar `java -version` y `mvn -version`.
2. Comprobar en Workbench que el servidor MySQL esté iniciado y que exista la base `exodus_1_0`. Si ya existe con las doce tablas, no ejecutar nuevamente el script. Si no existe, abrir y ejecutar `sql/exodus_1_0.sql`. Para probar el menú, disponer de al menos una categoría y un proveedor; si no existen, ejecutar opcionalmente `sql/catalogos_ejemplo.sql`.
3. Abrir la carpeta de este proyecto en Visual Studio Code y una terminal PowerShell. Configurar las variables únicamente para esa sesión (ajustar usuario y puerto a la instalación):

```powershell
$env:EXODUS_DB_URL = 'jdbc:mysql://localhost:3306/exodus_1_0'
$env:EXODUS_DB_USER = 'root'
$clave = Read-Host 'Contraseña de MySQL' -AsSecureString
$env:EXODUS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $clave).Password
mvn clean test-compile
```

4. Comprobar las operaciones CRUD mediante la prueba de integración (requiere acceso a las tablas). Los registros de prueba se crean en una transacción y se revierten al finalizar. MySQL puede avanzar los contadores AUTO_INCREMENT aunque se revierta la transacción.

```powershell
mvn exec:java "-Dexec.mainClass=exodus.PruebaCrud" "-Dexec.classpathScope=test"
```

5. Configurar la terminal para que reconozca correctamente las tildes y los caracteres especiales:

```powershell
chcp 65001
[Console]::InputEncoding = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
```

6. Compilar y ejecutar el programa:

```powershell
mvn compile exec:java
```

Seleccionar las opciones 1, 2 o 3, 4 y 5. Usar el ID mostrado al registrar un producto, así como los identificadores de catálogo que aparecen en la consola. Evitar eliminar registros existentes. La contraseña se proporciona por variable de entorno, no se almacena en archivos ni se incluye en Git. Al terminar, cerrar la terminal o eliminar las variables con `Remove-Item Env:EXODUS_DB_PASSWORD`.

## Prueba del modelo sin MySQL

```powershell
mvn exec:java "-Dexec.mainClass=exodus.PruebaProducto" "-Dexec.classpathScope=test"
```

## Repositorio

El código y el historial de cambios se gestionan con Git y GitHub. No se incluyen contraseñas, datos reales, archivos compilados ni configuraciones personales.
