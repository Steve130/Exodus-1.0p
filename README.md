# Exodus 1.0 - Módulo de productos web

GA7-220501096-AA2-EV02 - Módulos de software codificados y probados.

## Descripción

Exodus 1.0 es un sistema de gestión de inventarios para pequeñas y medianas empresas. En la evidencia anterior se desarrolló el módulo de productos en Java y se utilizó un menú de consola. En esta versión se agrega una interfaz web desde la cual se pueden registrar, consultar, editar y eliminar productos.

Para las interfaces se mantuvo el diseño anterior de Exodus, realizado con HTML, CSS y Bootstrap 5. Se sigue utilizando la base de datos MySQL de 12 tablas y la conexión mediante JDBC. Al editar un producto no se modifica la cantidad que hay en el inventario, ya que las entradas y salidas se manejarán en otro módulo.

Por ahora están disponibles las secciones de inventario y productos. Las demás secciones y el inicio de sesión se integrarán más adelante. Esta versión se debe ejecutar de forma local.

## Organización del proyecto

- `exodus.dominio`: clase Producto y validación de sus datos.
- `exodus.aplicacion`: operaciones de gestión de productos.
- `exodus.infraestructura`: conexión con MySQL y consultas SQL mediante JDBC.
- `exodus.presentacion`: menú de consola que se conserva de la versión anterior.
- `exodus.presentacion.web`: servlet que recibe los datos de los formularios y envía la información a las vistas.
- `src/main/webapp`: páginas JSP, estilos y recursos de la interfaz.
- `sql`: script de la base de datos y datos ficticios de ejemplo.
- `src/test/java`: pruebas del modelo y de las operaciones CRUD.

El servlet utiliza el método `doGet` para consultar el inventario, aplicar filtros y abrir los formularios. El método `doPost` se utiliza cuando se quiere registrar, editar o eliminar un producto. Las páginas JSP muestran los datos y formularios utilizando directivas, expresiones, condiciones y ciclos. En el código se utilizaron nombres descriptivos en español para facilitar su lectura y se agregaron comentarios donde son necesarios.

## Requisitos

- Java JDK 21.
- Apache Maven.
- Apache Tomcat 10.1 (utiliza Jakarta Servlet 6.0 y JSP 3.1).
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

La contraseña se solicita desde la terminal para no tener que escribirla en el código. Tomcat se debe iniciar desde esa misma terminal, ya que necesita las variables de conexión.

### 3. Compilar y ejecutar

Maven se utiliza para descargar las dependencias, compilar el código y generar el archivo `exodus.war`. Este archivo contiene la aplicación web que se va a ejecutar en Tomcat.

Descargar Tomcat 10.1 desde https://tomcat.apache.org/download-10.cgi y descomprimirlo. Para trabajar solo en el equipo local, editar `conf/server.xml` de Tomcat y agregar `address="127.0.0.1"` al conector HTTP del puerto 8080. Ajustar la ruta del siguiente ejemplo a la ubicación real de Tomcat:

```powershell
mvn clean package
$tomcat = 'C:\Tomcat'
$env:CATALINA_HOME = $tomcat
$env:CATALINA_BASE = $tomcat
Copy-Item .\target\exodus.war "$tomcat\webapps\exodus.war" -Force
& "$tomcat\bin\catalina.bat" run
```

Si Maven muestra un error, no continuar con la copia del WAR. Si ya hay una versión de Exodus desplegada, detener Tomcat antes de sustituir el WAR. Abrir `http://127.0.0.1:8080/exodus/` en el navegador. Para detener el servidor, presionar Ctrl+C en la terminal. No abrir el puerto a Internet.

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

### Resultados de las pruebas web

Para las pruebas desde el navegador utilicé Brave. Registré un producto, consulté sus datos y modifiqué el nombre, el precio y las existencias mínimas. Revisé los cambios en MySQL Workbench y comprobé que al editar el producto no cambiara la cantidad que había en el inventario. Al terminar eliminé el producto de prueba y comprobé que ya no apareciera.

También probé la búsqueda por nombre y código, los filtros por categoría y estado y la combinación de estos. Comprobé que no se permitiera registrar un producto con un código repetido o con datos incorrectos y que se pudiera cancelar la eliminación. Revisé que las tildes se mostraran correctamente y que el inventario y los formularios se adaptaran a pantallas pequeñas.

Al terminar, detener Tomcat y cerrar las terminales para retirar las variables de conexión.

## Repositorio

El código y el historial de cambios se gestionan con Git y GitHub.

https://github.com/Steve130/Exodus-1.0p
