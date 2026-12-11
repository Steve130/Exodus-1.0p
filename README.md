# Exodus 1.0 - Módulo web con Spring Boot

GA7-220501096-AA3-EV01 - Codificación de módulos del software stand-alone, web y móvil.

## Descripción

Exodus 1.0 es un sistema de gestión de inventarios para pequeñas y medianas empresas. En esta versión se incorpora Spring Boot al módulo web de productos. Se mantienen las funciones de registro, consulta, edición y eliminación de productos.

Para las interfaces se mantuvo el diseño anterior de Exodus, realizado con HTML, CSS y Bootstrap 5. Se sigue utilizando la base de datos MySQL de 12 tablas y la conexión mediante JDBC. Al editar un producto no se modifica la cantidad que hay en el inventario, ya que las entradas y salidas se manejarán en otro módulo.

Por ahora están disponibles las secciones de inventario y productos. Las demás secciones y el inicio de sesión se integrarán más adelante. Esta versión se debe ejecutar de forma local.

## Organización del proyecto

- `exodus.dominio`: clase Producto y validación de sus datos.
- `exodus.aplicacion`: operaciones de gestión de productos.
- `exodus.infraestructura`: conexión con MySQL y consultas SQL mediante JDBC.
- `exodus.presentacion`: menú de consola que se conserva de la versión anterior.
- `exodus.presentacion.web`: controlador de Spring MVC que recibe los datos de los formularios y envía la información a las vistas.
- `src/main/resources`: configuración de Spring Boot.
- `ExodusAplicacion.java`: clase que inicia la aplicación y configura la conexión y el servicio de productos.
- `src/main/webapp`: páginas JSP, estilos y recursos de la interfaz.
- `sql`: script de la base de datos y datos ficticios de ejemplo.
- `src/test/java`: pruebas del modelo y de las operaciones CRUD.

Spring MVC permite indicar qué método del controlador debe recibir cada solicitud. Se utiliza `@GetMapping` para consultar el inventario y abrir los formularios, y `@PostMapping` para registrar, editar o eliminar productos. Spring crea el servicio de productos y lo entrega al controlador, por lo que no es necesario crearlo dentro de cada solicitud.

## Requisitos

- Java JDK 21.
- Apache Maven.
- Spring Boot 4.1.3 y Tomcat integrado (Maven descarga las dependencias).
- MySQL Server.
- Visual Studio Code y MySQL Workbench (herramientas de apoyo).

## Ejecución en Windows

### 1. Preparar MySQL

Iniciar MySQL y abrir MySQL Workbench. Si la base de datos `exodus_1_0` no existe, ejecutar el archivo `sql/exodus_1_0.sql`. Si ya se tiene la base de datos creada con la estructura del proyecto, no es necesario volver a ejecutar ese archivo.

En caso de no tener categorías o proveedores, se pueden agregar datos de ejemplo ejecutando `sql/catalogos_ejemplo.sql`. Utilizar una base de datos de prueba.

### 2. Configurar la conexión

Abrir PowerShell en la carpeta del proyecto. Ajustar el puerto y usuario si es necesario:

```powershell
$env:EXODUS_DB_URL = 'jdbc:mysql://localhost:3306/exodus_1_0'
$env:EXODUS_DB_USER = 'root'
$clave = Read-Host 'Contraseña de MySQL' -AsSecureString
$env:EXODUS_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $clave).Password
```

La contraseña se solicita desde la terminal para no tener que escribirla en el código. La aplicación se debe iniciar desde esa misma terminal para que pueda utilizar las variables de conexión.

### 3. Compilar y ejecutar

Maven descarga las dependencias, compila el código y genera el archivo `exodus.war`. Spring Boot incluye el servidor Tomcat, por lo que no es necesario copiar el archivo a una instalación externa.

```powershell
mvn clean package
java -jar .\target\exodus.war
```

Si Maven muestra un error, no ejecutar el segundo comando. Abrir `http://127.0.0.1:8080/exodus/` en el navegador. Si hay otro Tomcat utilizando el puerto 8080, detenerlo antes de iniciar la aplicación. Para detener el servidor, presionar Ctrl+C. No abrir el puerto a Internet.

## Pruebas

El proyecto incluye dos clases de prueba: `PruebaProducto`, que comprueba las validaciones de los datos de un producto, y `PruebaCrud`, que verifica el registro, la consulta, la modificación y la eliminación de productos en MySQL.

Abrir otra terminal en la carpeta del proyecto, configurar las variables de conexión del paso 2 y ejecutar los siguientes comandos:

```powershell
mvn test-compile
mvn exec:java "-Dexec.mainClass=exodus.PruebaProducto" "-Dexec.classpathScope=test"
mvn exec:java "-Dexec.mainClass=exodus.PruebaCrud" "-Dexec.classpathScope=test"
```

La prueba CRUD utiliza una transacción y revierte los cambios al terminar para no dejar los datos de prueba en las tablas. Los contadores de ID de MySQL pueden avanzar aunque se reviertan los cambios.

Para comprobar la interfaz web:

1. Consultar el inventario y utilizar los filtros por nombre o código, categoría y estado.
2. Registrar un producto ficticio con un código que no exista, precio, cantidad, categoría, proveedor y existencias mínimas.
3. Buscar el producto y editar su nombre o precio. Comprobar que las existencias actuales se conservan.
4. Intentar registrar el mismo código y verificar que no se duplica.
5. Eliminar el producto de prueba y comprobar que ya no aparece en el inventario.
6. Consultar MySQL Workbench para verificar los cambios.

Al terminar, detener la aplicación y cerrar las terminales para retirar las variables de conexión.

## Repositorio

El código y el historial de cambios se gestionan con Git y GitHub.

https://github.com/Steve130/Exodus-1.0p
