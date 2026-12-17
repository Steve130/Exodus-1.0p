# Exodus 1.0 - Aplicación web y servicios REST

GA7-220501096-AA5-EV03 - Diseño y desarrollo de servicios web - proyecto.

## Descripción

Exodus 1.0 es un sistema de gestión de inventarios para pequeñas y medianas empresas. En esta versión utilicé Spring Boot y Spring MVC para integrar los módulos web de Exodus. Se mantuvo el diseño anterior con JSP, HTML, CSS y Bootstrap 5, y la conexión con MySQL mediante JDBC. Incorporé componentes de React y servicios web REST para utilizar las funciones del sistema mediante solicitudes HTTP.

## Funciones

- Productos e inventario: registro, consulta, edición, eliminación y filtros por nombre, código, categoría, estado y fecha de movimientos. Las existencias se modifican mediante movimientos. No se eliminan productos con movimientos o alertas asociados.
- Movimientos: entradas con fecha y proveedor seleccionado y salidas con motivo. Se valida la cantidad disponible y se pueden consultar los últimos 100 movimientos registrados.
- Alertas: se generan cuando las existencias llegan al mínimo o quedan por debajo. Se conserva una alerta activa por producto y se cierra al superar el mínimo.
- Usuarios: registro, búsqueda, edición, asignación de roles, activación y desactivación de cuentas.
- Reportes: inventario, productos agotados y movimientos en PDF o Excel, con filtros opcionales por fecha, mediante PDFBox y Apache POI.
- Bitácora: consulta de fecha, usuario y acción registrada, con filtros por periodo y correo.
- Respaldos: generación automática con frecuencia configurable, generación manual, descarga y restauración de copias SQL. Antes de restaurar se genera una copia de la base actual.

El acceso depende del rol de cada cuenta. Spring Security comprueba las credenciales, los permisos y los formularios. Las contraseñas se guardan con BCrypt. Después de cinco intentos fallidos la cuenta se bloquea durante 15 minutos. La sesión se cierra después de 30 minutos de inactividad. Al modificar una cuenta, sus sesiones anteriores dejan de ser válidas cuando el usuario vuelve a realizar una solicitud al servidor.

## Organización del proyecto

Se mantienen las cuatro capas definidas para Exodus:

- `exodus.dominio`: datos y validaciones de las entidades.
- `exodus.aplicacion`: servicios y reglas de negocio.
- `exodus.infraestructura`: conexión y consultas parametrizadas a MySQL.
- `exodus.presentacion`: menú de consola, controladores web de Spring MVC y controladores REST.

Las vistas JSP y los estilos están en `src/main/webapp`, la configuración en `src/main/resources`, los scripts de la base de datos en `sql` y las pruebas en `src/test/java`. La clase `ExodusAplicacion` inicia el servidor integrado.

Los controladores reciben las solicitudes y utilizan los servicios para realizar las operaciones. Al registrar un movimiento, el cambio de existencias, el historial y la actualización de alertas se realizan dentro de una transacción. Si falla la operación, se revierten los cambios.

## Componente front-end con React

Incorporé React a las interfaces de Exodus, manteniendo el diseño anterior con JSP, CSS y Bootstrap.

Organicé los componentes según las funciones de cada módulo, reutilizando campos, botones, tablas y mensajes. También utilicé estados de React para mostrar u ocultar las contraseñas y controlar los campos del formulario de movimientos.

Se mantiene la comunicación con los controladores de Spring MVC. Las validaciones de negocio, los permisos y la conexión con MySQL siguen a cargo del servidor.

### Organización del front-end

- `frontend/src/app.jsx`: componentes de React.
- `frontend/package.json`: dependencias y comando de compilación.
- `frontend/package-lock.json`: versiones de las dependencias.
- `src/main/webapp/vendor/exodus-react.js`: archivo JavaScript compilado.

### Compilación

Para el desarrollo utilicé React y React DOM 18.3.1, esbuild 0.25.12, Node.js 26.13.1 y npm 11.20.0.

Si se realizan cambios en los componentes de React, ejecutar desde la carpeta del proyecto:

```powershell
cd frontend
npm.cmd ci
npm.cmd run build
cd ..
mvn clean package
```

El archivo JavaScript compilado se incluye en el repositorio. Si no se realizan cambios en los componentes, se puede compilar y ejecutar Exodus directamente con Maven y Java.

La carpeta `node_modules` no se incluye en el repositorio.

### Comprobación de las interfaces

El 17 de diciembre compilé el front-end y comprobé desde el navegador el funcionamiento del acceso, los formularios, los filtros y la navegación entre los módulos. Se mantuvo el diseño y el funcionamiento anterior de las interfaces.

## Servicios web REST

Implementé los servicios REST utilizando Spring Boot y los servicios de aplicación que ya estaban definidos en Exodus. Se conservan las interfaces JSP y React, las reglas de negocio y la estructura de la base de datos.

La dirección base de la API es `http://127.0.0.1:8080/exodus/api`.

Los servicios permiten realizar operaciones de acceso, inventario, productos, movimientos, alertas, reportes, usuarios, respaldos, bitácora y consulta de catálogos.

Para el acceso utilicé la autenticación de Spring Security mediante sesiones. Las solicitudes conservan la cookie JSESSIONID y utilizan un token CSRF para las operaciones que modifican información. Cada servicio comprueba los permisos de la cuenta autenticada.

Las rutas, métodos HTTP, permisos, parámetros, ejemplos de solicitudes y códigos de respuesta se describen en [API.md](API.md).

### Comprobación de los servicios

Realicé las pruebas de la API desde PowerShell y curl, utilizando una base de datos independiente.

- Comprobé el acceso con los cinco roles, las restricciones de permisos y el rechazo de solicitudes POST y DELETE sin token CSRF.
- Registré un producto con 10 unidades y modifiqué su precio. Registré una entrada de 5 unidades y una salida de 13. Las existencias quedaron en 2 unidades y se generó una alerta. Después registré otra entrada de 5 unidades y comprobé el cierre de la alerta.
- Comprobé el rechazo de códigos duplicados, cantidades negativas, salidas superiores al stock y la eliminación de productos con movimientos asociados.
- Generé reportes de inventario, movimientos y productos agotados. Abrí los archivos PDF y Excel descargados para revisar su contenido. También comprobé el rechazo de formatos inválidos y rangos de fechas invertidos.
- Registré un usuario, modifiqué su nombre y rol, desactivé y reactivé su cuenta. Comprobé el rechazo de correos duplicados y contraseñas demasiado cortas.
- Configuré la frecuencia de respaldo, generé y descargué una copia SQL. Modifiqué el precio de un producto de 30000 a 35000 y restauré la copia. Comprobé la recuperación de los datos y el cierre de sesión.
- Consulté la bitácora y comprobé el cierre de sesión mediante la API.

Finalmente, comprobé desde el navegador que las interfaces web continuaran funcionando y que se pudieran consultar los datos registrados mediante los servicios REST.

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

Antes de modificar una base de datos existente, realizar una copia de respaldo. Si todavía no se han aplicado los cambios de esta versión, ejecutar los siguientes archivos en MySQL Workbench, en este orden:

- `sql/preparar_movimientos.sql`: agrega el proveedor a los movimientos y crea el usuario de demostración para conservar el historial. No modifica el proveedor de los movimientos anteriores.
- `sql/preparar_usuarios.sql`: agrega los roles y permisos.
- `sql/preparar_acceso.sql`: permite guardar los intentos fallidos y el bloqueo de las cuentas.
- `sql/preparar_sesiones.sql`: agrega la versión de acceso de cada cuenta.

Se conservan las doce tablas y los registros anteriores. Para las alertas no se necesita otro script.

Para probar los módulos con las cuentas de ejemplo, ejecutar `sql/cuentas_ejemplo.sql` después de los archivos anteriores. Este archivo no cambia las cuentas que ya existen.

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

Si no se utilizaron las cuentas de ejemplo, crear el administrador inicial antes de iniciar el servidor. Utilizar un correo de prueba y una contraseña de al menos 8 caracteres (máximo 72 bytes). La contraseña se solicita en la terminal y no se guarda en el repositorio. Utilizar una contraseña exclusiva para esta cuenta de prueba.

```powershell
$env:EXODUS_ADMIN_NOMBRE = 'Administrador local'
$env:EXODUS_ADMIN_CORREO = 'admin@example.com'
$claveAdmin = Read-Host 'Contraseña del administrador' -AsSecureString
$env:EXODUS_ADMIN_CLAVE = [System.Net.NetworkCredential]::new('', $claveAdmin).Password
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=runtime" "-Dexec.args=-cp %classpath exodus.presentacion.CrearAdministrador"
Remove-Item Env:EXODUS_ADMIN_CLAVE, Env:EXODUS_ADMIN_NOMBRE, Env:EXODUS_ADMIN_CORREO
$claveAdmin = $null
```

El comando no cambia la contraseña ni crea otra cuenta si ya existe un administrador. El administrador del sistema tiene permisos administrativos y no tiene acceso al inventario. Para probar los módulos operativos desde el navegador se necesitará una cuenta con los permisos correspondientes, que se puede crear desde Usuarios. Para ejecutar las pruebas de Java no es necesario iniciar sesión desde el navegador.

```powershell
java -jar .\target\exodus.war
```

Si Maven muestra un error, no iniciar la aplicación. Abrir `http://127.0.0.1:8080/exodus/` en el navegador. Si Exodus ya está abierto, detenerlo antes de volver a compilar o iniciar el servidor. Para detener el servidor, presionar Ctrl+C. No abrir el puerto a Internet.

## Cuentas de prueba

Si se ejecutó `sql/cuentas_ejemplo.sql` en una base de datos nueva, se puede ingresar con cualquiera de estas cuentas:

| Correo | Contraseña | Rol |
| --- | --- | --- |
| admin@example.com | admin123 | Administrador del sistema |
| personal@example.com | admin123 | Personal administrativo |
| supervisor@example.com | admin123 | Supervisor de bodega |
| logistica@example.com | admin123 | Gerente de logística |
| bd@example.com | admin123 | Administrador de base de datos |

Estas cuentas son ficticias y se utilizan solo para probar Exodus de forma local. Si alguna cuenta ya existía, se conserva su contraseña anterior. No utilizar estas cuentas en producción ni abrir el servidor a Internet.

## Pruebas

Para ejecutar las pruebas, abrir otra terminal en el proyecto y configurar las variables de conexión del paso 2. Utilizar únicamente una base de datos de prueba.

```powershell
mvn test-compile
mvn exec:java "-Dexec.mainClass=exodus.PruebaProducto" "-Dexec.classpathScope=test"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.PruebaCrud"
mvn exec:java "-Dexec.mainClass=exodus.PruebaMovimiento" "-Dexec.classpathScope=test"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaMovimientosMySql"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaAlertasMySql"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaAccesoMySql"
mvn exec:exec "-Dexec.executable=java" "-Dexec.classpathScope=test" "-Dexec.args=-cp %classpath exodus.aplicacion.PruebaUsuariosMySql"
```

Las clases de prueba tienen un método `main`, por lo que `mvn clean package` las compila pero no ejecuta sus comprobaciones. Las pruebas con MySQL se ejecutan en procesos independientes y revierten sus datos de prueba al finalizar. Los registros creados desde el navegador sí se conservan.

### Resultados obtenidos durante el desarrollo

- Productos y CRUD: comprobé las validaciones, el registro, la consulta, la edición y la eliminación de productos, y que la edición conserve las existencias.
- Movimientos: registré una entrada de 20 unidades, una salida de 5 y otra entrada de 10. El inventario mostró 25 unidades. También comprobé el rechazo de cantidades inválidas y salidas sin motivo o superiores al stock.
- Alertas: comprobé la generación al llegar al mínimo, que no se duplicaran y que se cerraran al recuperar las existencias. También probé los cambios del mínimo.
- Usuarios: comprobé el registro, la búsqueda, la edición, el rechazo de correos duplicados y el acceso según el rol.
- Reportes y respaldos: generé reportes PDF y Excel y una copia SQL. Comprobé la restauración de la copia en una base de prueba independiente y consulté el registro de operaciones en Bitácora.

El 15 de diciembre compilé el proyecto con Maven. Se compilaron las 39 clases de producción y las 7 clases de prueba, y se generó el archivo `target/exodus.war`. Las pruebas funcionales se realizaron por separado durante el desarrollo.

El 17 de diciembre probé los filtros por fecha y usuario, el registro de entradas con fecha y proveedor y la descarga de reportes. Comprobé que no se aceptaran fechas futuras ni rangos invertidos. En Excel revisé que los precios y las cantidades fueran numéricos.

Para probar la restauración utilicé una base de datos independiente. Registré un producto con precio de 25000, generé un respaldo y cambié el precio a 30000. Al restaurar, el precio volvió a 25000. También comprobé la copia previa y el cierre de sesión.

Cambié la frecuencia a tres días y reinicié Exodus para comprobar que se conservara. Modifiqué la fecha del último respaldo en la base de pruebas para simular el vencimiento del plazo. Comprobé el aviso de error con una fecha de control inválida, sin provocar un fallo de MySQL. Al finalizar dejé nuevamente la frecuencia en siete días.

El 17 de diciembre volví a ejecutar las siete clases de prueba. Se completaron 68 comprobaciones: 11 de productos, 9 de CRUD, 11 de movimientos, 6 de movimientos con MySQL, 10 de alertas, 10 de acceso y 11 de usuarios. La prueba de usuarios falló inicialmente porque dos nombres de roles tenían caracteres incorrectos después de importar los datos. Corregí los nombres en la base de pruebas y ejecuté nuevamente esa prueba sin modificar Java.

Desde el navegador comprobé el rechazo de una salida superior al stock, el registro de una salida de 10 unidades y la generación de la alerta y del reporte de agotados. También probé los campos obligatorios, el límite de 30 caracteres del código, el registro de nombres con tildes y ñ y la restricción de eliminación de productos con movimientos o alertas asociados.

## Alcance y uso local

Esta versión comprende el módulo web y los servicios REST. El filtro de inventario por fechas muestra las existencias actuales de los productos que tuvieron movimientos durante el periodo, no las existencias de una fecha anterior.

Para generar y restaurar respaldos se necesitan `mysqldump` y `mysql` en PATH o en la ubicación habitual de MySQL Server 8.0 en Windows. Las copias se guardan en `.exodus/respaldos`, dentro de la carpeta del usuario de Windows, separadas por servidor y base de datos. Las copias anteriores no se trasladan automáticamente.

La aplicación comprueba si hay un respaldo pendiente al iniciar y cada hora mientras está abierta. La frecuencia y el último resultado se guardan en archivos locales. En Bitácora se registran los cambios de frecuencia y las operaciones manuales. El resultado automático se consulta en Respaldos, no en Bitácora. Los avisos de error se muestran en Respaldos y en la consola, sin enviar correos.

Realizar las pruebas de restauración en una base independiente y sin otras operaciones en curso. Si falla una restauración, algunos cambios pueden quedar aplicados. No publicar las copias SQL ni las credenciales. El menú de consola se conserva para desarrollo local y no utiliza la autenticación web.

## Repositorio

El código y el historial de cambios se gestionan con Git y GitHub.

https://github.com/Steve130/Exodus-1.0p
