# Exodus 1.0 - Módulo web con Spring Boot

GA7-220501096-AA3-EV01 - Codificación de módulos del software stand-alone, web y móvil.

## Descripción

Exodus 1.0 es un sistema de gestión de inventarios para pequeñas y medianas empresas. En esta versión se incorpora Spring Boot al módulo web de productos. Se mantienen las funciones de registro, consulta, edición y eliminación de productos. También se incorpora el registro de entradas y salidas de mercancía.

Para las interfaces se mantuvo el diseño anterior de Exodus, realizado con HTML, CSS y Bootstrap 5. Se sigue utilizando la base de datos MySQL de 12 tablas y la conexión mediante JDBC. Al editar un producto no se modifica la cantidad que hay en el inventario. Para cambiar las existencias se debe registrar una entrada o una salida desde Movimientos. La cantidad que se asigna al registrar un producto nuevo se conserva como stock inicial.

Por ahora están disponibles las secciones de inventario, productos, movimientos y alertas. Cada movimiento se registra junto con la actualización de las existencias. En las entradas se guarda el proveedor asociado al producto y en las salidas se debe indicar el motivo. Se puede consultar el historial de los últimos 100 movimientos. Al seleccionar un producto se muestran sus existencias y el campo de motivo solo aparece cuando se selecciona Salida, si JavaScript está habilitado. La cantidad disponible se vuelve a comprobar en el servidor al registrar el movimiento.

Cuando las existencias de un producto llegan al mínimo o quedan por debajo, se genera una alerta. Si ya hay una activa, se conserva la misma. Al superar el mínimo, la alerta se cierra y queda disponible para consulta. El inventario muestra un aviso cuando hay productos que necesitan reposición. En Alertas se pueden consultar las activas y las cerradas. Las cantidades mostradas corresponden al inventario actual, no a las que había cuando se creó la alerta.

Esta versión se debe ejecutar de forma local con datos de prueba. Se agregó el inicio de sesión con Spring Security. Los permisos se consultan en MySQL al iniciar sesión y se comprueban en las solicitudes web. Los nuevos movimientos se asocian al usuario de la sesión. El usuario ficticio se conserva para el historial y las pruebas, pero no puede iniciar sesión. El administrador inicial se crea desde la terminal. Desde Usuarios puede registrar, buscar, editar, activar y desactivar cuentas, asignar roles y consultar los permisos de cada rol. Las desactivaciones conservan el historial. Las modificaciones se registran en la bitácora; su interfaz se integrará con los demás módulos.

Las contraseñas se guardan mediante BCrypt, no como texto. Después de cinco intentos fallidos consecutivos se bloquea la cuenta durante 15 minutos. Los intentos se guardan en MySQL y se reinician al acceder correctamente. Se utiliza el token de Spring Security para comprobar los formularios. La sesión se cierra después de 30 minutos de inactividad o cuando el usuario pulsa Cerrar sesión. Si se modifica o desactiva una cuenta, sus sesiones anteriores se invalidan en la siguiente solicitud. Los roles y permisos se vuelven a comprobar en MySQL. No se permite desactivar la propia cuenta ni cambiar su rol desde la interfaz.

## Organización del proyecto

- `exodus.dominio`: clases Producto y Movimiento, validación de sus datos y representación de los movimientos y alertas registrados.
- `exodus.aplicacion`: operaciones de gestión de productos, registro de movimientos y actualización de alertas.
- `exodus.infraestructura`: conexión con MySQL y consultas SQL mediante JDBC.
- `exodus.presentacion`: menú de consola que se conserva de la versión anterior.
- `exodus.presentacion.web`: controladores de Spring MVC que reciben los datos de los formularios y envían la información a las vistas.
- `src/main/resources`: configuración de Spring Boot.
- `ExodusAplicacion.java`: clase que inicia la aplicación y configura la conexión y los servicios de productos, movimientos y alertas.
- `src/main/webapp`: páginas JSP, estilos y recursos de la interfaz.
- `sql`: script de la base de datos y datos ficticios de ejemplo.
- `src/test/java`: pruebas del modelo, de las operaciones CRUD, de los movimientos y de las alertas.

Spring MVC permite indicar qué método del controlador debe recibir cada solicitud. Se utiliza `@GetMapping` para consultar el inventario y abrir los formularios, y `@PostMapping` para registrar movimientos y registrar, editar o eliminar productos. Spring crea los servicios y los entrega a los controladores, por lo que no es necesario crearlos dentro de cada solicitud.

Para registrar un movimiento se utiliza una transacción en MySQL. Si el registro falla, el cambio de existencias también se revierte. Se bloquea el producto durante la operación para evitar que dos movimientos simultáneos utilicen una cantidad desactualizada. La alerta también se actualiza dentro de la transacción. Al registrar un producto o modificar su mínimo se comprueba si necesita una alerta. Al iniciar Exodus se revisan las existencias de los productos que ya estaban registrados. Se utiliza la tabla AlertaStock de la base de datos sin modificar su estructura.

## Requisitos

- Java JDK 21.
- Apache Maven.
- Spring Boot 4.1.3, Spring Security y Tomcat integrado (Maven descarga las dependencias).
- MySQL Server.
- Visual Studio Code y MySQL Workbench (herramientas de apoyo).

## Ejecución en Windows

### 1. Preparar MySQL

Iniciar MySQL y abrir MySQL Workbench. Si la base de datos `exodus_1_0` no existe, ejecutar el archivo `sql/exodus_1_0.sql`. Si ya se tiene la base de datos creada con la estructura del proyecto, no es necesario volver a ejecutar ese archivo.

En caso de no tener categorías o proveedores, se pueden agregar datos de ejemplo ejecutando `sql/catalogos_ejemplo.sql`. Utilizar una base de datos de prueba.

Antes de modificar una base de datos existente, realizar una copia de respaldo. Ejecutar `sql/preparar_movimientos.sql` desde MySQL Workbench. Este archivo agrega el identificador del proveedor a la tabla de movimientos y crea el usuario ficticio necesario para las pruebas. Se mantienen las doce tablas y no se eliminan los registros anteriores. El script se puede ejecutar nuevamente sin duplicar el usuario. Si hay movimientos anteriores, su proveedor no se modifica ni se supone cuál era. Para las alertas no se necesita otro script. Ejecutar también `sql/preparar_usuarios.sql` para agregar roles y permisos, y `sql/preparar_acceso.sql` para guardar los intentos de acceso y el bloqueo. Ejecutar después `sql/preparar_sesiones.sql` para agregar la versión de acceso de cada cuenta. Se mantienen las doce tablas.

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
```

La primera vez, crear el administrador inicial antes de iniciar el servidor. Utilizar un correo de prueba y una contraseña de al menos 8 caracteres (máximo 72 bytes). La contraseña se solicita en la terminal y no se guarda en el repositorio. Para las pruebas locales se puede utilizar una contraseña sencilla que no se use en otras cuentas.

```powershell
$env:EXODUS_ADMIN_NOMBRE = 'Administrador local'
$env:EXODUS_ADMIN_CORREO = 'admin@example.com'
$claveAdmin = Read-Host 'Contraseña del administrador' -AsSecureString
$env:EXODUS_ADMIN_CLAVE = [System.Net.NetworkCredential]::new('', $claveAdmin).Password
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=runtime" "-Dexec.args=-cp %classpath exodus.presentacion.CrearAdministrador"
Remove-Item Env:EXODUS_ADMIN_CLAVE, Env:EXODUS_ADMIN_NOMBRE, Env:EXODUS_ADMIN_CORREO
$claveAdmin = $null
```

El comando no cambia la contraseña ni crea otra cuenta si ya existe un administrador. El administrador del sistema tiene permisos administrativos y no tiene acceso al inventario. Para probar los módulos operativos desde el navegador se necesitará una cuenta con los permisos correspondientes, que se puede crear desde Usuarios. Las cuentas de prueba de las pruebas automatizadas no necesitan iniciar sesión en el navegador.

```powershell
java -jar .\target\exodus.war
```

Si Maven muestra un error, no iniciar la aplicación. Abrir `http://127.0.0.1:8080/exodus/` en el navegador. Si hay otro Tomcat utilizando el puerto 8080, detenerlo antes de iniciar la aplicación. Para detener el servidor, presionar Ctrl+C. No abrir el puerto a Internet.

## Pruebas

El proyecto incluye las clases de prueba `PruebaProducto`, que comprueba las validaciones de los datos de un producto, y `PruebaCrud`, que verifica el registro, la consulta, la modificación y la eliminación de productos en MySQL. También incluye `PruebaMovimiento`, que comprueba las cantidades y motivos, y `PruebaMovimientosMySql`, que comprueba el registro de movimientos, los cambios de existencias y la reversión de una operación de prueba. `PruebaAlertasMySql` comprueba la generación de alertas, el cierre, los cambios del mínimo y que no se dupliquen.

Abrir otra terminal en la carpeta del proyecto, configurar las variables de conexión del paso 2 y ejecutar los siguientes comandos:

```powershell
mvn test-compile
mvn exec:java "-Dexec.mainClass=exodus.PruebaProducto" "-Dexec.classpathScope=test"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.PruebaCrud"
mvn exec:java "-Dexec.mainClass=exodus.PruebaMovimiento" "-Dexec.classpathScope=test"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaMovimientosMySql"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaAlertasMySql"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaAccesoMySql"
```

Las pruebas que utilizan MySQL se ejecutan con `exec:exec` para que cada una se inicie en un proceso de Java independiente. Así se evita el aviso de Maven que aparecía al finalizar las pruebas con `exec:java`.

Las pruebas de CRUD, movimientos y alertas en MySQL utilizan una transacción y revierten los cambios al terminar para no dejar los datos de prueba en las tablas. Los contadores de ID de MySQL pueden avanzar aunque se reviertan los cambios.

Para comprobar los módulos operativos de la interfaz web se necesita iniciar sesión con un usuario que tenga los permisos correspondientes:

1. Consultar el inventario y utilizar los filtros por nombre o código, categoría y estado.
2. Registrar un producto ficticio con un código que no exista, precio, cantidad, categoría, proveedor y existencias mínimas. Para probar la eliminación sin historial, asignar una cantidad superior al mínimo.
3. Buscar el producto y editar su nombre o precio. Comprobar que las existencias actuales se conservan.
4. Intentar registrar el mismo código y verificar que no se duplica.
5. Eliminar el producto de prueba y comprobar que ya no aparece en el inventario.
6. Consultar MySQL Workbench para verificar los cambios.
7. En Movimientos, registrar una entrada y comprobar que aumenten las existencias. Registrar una salida con un motivo y comprobar que disminuyan.
8. Intentar registrar una salida superior al stock disponible y una salida sin motivo. Comprobar que no se registren.
9. Consultar el historial y verificar la fecha, el producto, el tipo, la cantidad, el usuario y el proveedor o motivo correspondiente.

10. Registrar un producto ficticio con 6 unidades y mínimo de 5. Registrar una salida de una unidad y consultar Alertas. Registrar otra salida de una unidad y comprobar que se conserva una sola alerta activa.
11. Registrar una entrada de dos unidades y comprobar que la alerta se cierra. Consultar las alertas cerradas.
12. Modificar el mínimo del producto y comprobar que se actualiza la alerta sin cambiar las existencias.

Los productos que tienen movimientos o alertas asociados no se pueden eliminar, aunque la alerta esté cerrada. Esto permite conservar el historial.

Realizar estas operaciones únicamente con productos ficticios. Los movimientos registrados desde el navegador se guardan en la base de datos de prueba; no se revierten automáticamente.

### Resultados de las pruebas de movimientos

Para las pruebas desde Brave utilicé un teclado mecánico que tenía cero unidades. Registré una entrada de 20 unidades, una salida de 5 por venta y otra entrada de 10. También intenté registrar una salida superior a las existencias, una salida sin motivo y entradas con cantidades de cero y negativas. El sistema rechazó estas operaciones y en el historial quedaron los tres movimientos válidos. Al consultar el inventario comprobé que el producto tenía 25 unidades. También comprobé que al seleccionar un producto se mostraran sus existencias y que el motivo de salida solo apareciera al seleccionar Salida.

Desde la terminal ejecuté `PruebaMovimiento` y las 11 comprobaciones fueron correctas. También ejecuté `PruebaMovimientosMySql`, que comprobó las entradas, las salidas, el historial y la reversión de los cambios cuando se produce un error en la base de datos.

### Resultados de las pruebas de alertas

Para las pruebas desde Brave registré un mouse con 6 unidades y un mínimo de 5. Al registrar una salida de una unidad se generó una alerta. Registré otra salida de una unidad y comprobé que se conservó la misma alerta. Después registré una entrada de dos unidades y la alerta dejó de estar activa.

También edité el producto y cambié el mínimo a 6. Se generó una alerta sin modificar las existencias actuales y apareció el aviso de reposición en el inventario. Al devolver el mínimo a 5, la alerta se cerró.

Volví a ejecutar las pruebas de productos, CRUD y dominio de movimientos. Las 11 comprobaciones de productos, las operaciones CRUD y las 11 comprobaciones de movimientos fueron correctas. Ejecuté `PruebaAlertasMySql` y las 10 comprobaciones fueron correctas. Los cambios de las pruebas en MySQL se revirtieron al terminar.

También volví a ejecutar las pruebas de CRUD, movimientos y alertas con `exec:exec`. Las tres terminaron correctamente y ya no apareció el aviso del hilo de limpieza de MySQL. En total se superaron 47 comprobaciones. Algunos mensajes con tildes se mostraron con caracteres incorrectos en la terminal de Windows, pero las operaciones y las pruebas terminaron correctamente.

Al terminar, detener la aplicación y cerrar las terminales para retirar las variables de conexión.

### Pruebas de acceso

Para comprobar la validación de las credenciales, el bloqueo, los permisos y las cuentas inactivas, ejecutar con las variables de conexión configuradas:

```powershell
mvn test-compile
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaAccesoMySql"
```

La cuenta ficticia de esta prueba se crea dentro de una transacción y se revierte al terminar. Para comprobar el acceso del administrador inicial, abrir Exodus sin sesión, iniciar sesión, intentar abrir directamente `/exodus/productos` y cerrar sesión. El acceso directo al inventario debe ser rechazado. No compartir las credenciales de acceso ni abrir el servidor a Internet. La consola Java anterior se conserva como herramienta de desarrollo local y no utiliza la autenticación web.

### Pruebas de usuarios

Después de preparar las tablas, ejecutar con las variables de conexión configuradas:

```powershell
mvn test-compile
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaUsuariosMySql"
```

La prueba utiliza cuentas ficticias en una transacción que se revierte al finalizar. Desde el navegador, iniciar sesión como administrador, registrar una cuenta de supervisor con correo de ejemplo y una contraseña de al menos ocho caracteres, intentar registrar un correo duplicado, editar los datos y comprobar sus permisos. Iniciar sesión con esa cuenta en otra ventana privada y verificar que puede consultar inventario, movimientos y alertas, pero no Usuarios. Desactivar la cuenta desde la sesión de administrador y comprobar que pierde el acceso al actualizar la ventana privada. Activarla de nuevo y verificar el inicio de sesión. No utilizar contraseñas de otras cuentas. Los cambios realizados desde la interfaz se conservan en la base de datos de prueba.

## Repositorio

El código y el historial de cambios se gestionan con Git y GitHub.

https://github.com/Steve130/Exodus-1.0p
