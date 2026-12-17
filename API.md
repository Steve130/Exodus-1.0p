# Servicios web de Exodus 1.0

GA7-220501096-AA5-EV03 - Diseño y desarrollo de servicios web - proyecto.

La API utiliza los servicios de aplicación de Exodus y la misma base de datos MySQL. Los controladores REST se incorporan sin sustituir las vistas JSP y React.

## Acceso

Dirección base: `http://127.0.0.1:8080/exodus/api`. Iniciar Exodus siguiendo el README. Las solicitudes conservan la cookie JSESSIONID. Para iniciar sesión:

1. GET `/csrf`: devuelve `token` y `encabezado`. Conservar la cookie de sesión.
2. POST `/acceso`: enviar `correo` y `clave` como `application/x-www-form-urlencoded`, junto con el encabezado CSRF obtenido. Devuelve 200 si las credenciales son correctas o 401 si son incorrectas.
3. GET `/csrf` nuevamente después de iniciar sesión. Utilizar el nuevo token en POST, PUT, PATCH y DELETE. Las solicitudes con cuerpo de datos utilizan `application/json`, excepto el acceso.
4. POST `/salir`: enviar el token CSRF. Devuelve 200 y cierra la sesión.

No se requiere token JWT. Los permisos corresponden a la cuenta autenticada.

## Inventario y productos

| Método y ruta | Datos | Permiso | Respuesta correcta |
|---|---|---|---|
| GET `/inventario` | Parámetros opcionales buscar, categoria (ID), estado (bajo o disponible), desde, hasta | CONSULTAR_INVENTARIO | 200, lista de productos |
| GET `/productos/{id}` | ID del producto | CONSULTAR_INVENTARIO | 200, producto |
| POST `/productos` | Código, nombre, precio, cantidad inicial, mínimo, categoría y proveedor | REGISTRAR_PRODUCTOS | 201, ID y mensaje |
| PUT `/productos/{id}` | Datos del producto, sin cantidad inicial | EDITAR_PRODUCTOS | 200, mensaje |
| DELETE `/productos/{id}` | ID del producto | ELIMINAR_PRODUCTOS | 200, mensaje |

Ejemplo de registro:

```json
{"codigo":"API001","nombre":"Mouse de prueba","precio":25000,"cantidad":10,"minimo":2,"categoria":1,"proveedor":1}
```

Consultar los identificadores reales en `/catalogos`. Para modificar se envían los mismos campos excepto cantidad. Las existencias no se modifican mediante PUT. Se rechazan códigos duplicados, cantidades negativas y referencias inválidas. No se eliminan productos con movimientos o alertas asociados.

## Movimientos y alertas

| Método y ruta | Datos | Permiso | Respuesta correcta |
|---|---|---|---|
| GET `/movimientos` | Sin parámetros | REGISTRAR_MOVIMIENTOS | 200, historial reciente |
| POST `/movimientos` | Producto, tipo, cantidad, fecha y proveedor para entrada; motivo para salida | REGISTRAR_MOVIMIENTOS | 201, mensaje |
| GET `/alertas` | estado: ACTIVA (predeterminado) o CERRADA | CONSULTAR_ALERTAS | 200, lista de alertas |

Entrada (sustituir fecha por una fecha válida no futura e identificadores por los existentes):

```json
{"producto":1,"tipo":"ENTRADA","cantidad":5,"fecha":"2026-12-17","proveedor":1}
```

Salida:

```json
{"producto":1,"tipo":"SALIDA","cantidad":2,"motivo":"Venta"}
```

Los motivos permitidos son Venta, Devolución y Ajuste. No se permiten salidas superiores a las existencias. Los movimientos actualizan el stock y las alertas mediante los servicios existentes.

## Reportes

GET `/reportes?tipo=inventario&formato=pdf` requiere GENERAR_REPORTES. Los tipos son inventario, movimientos y agotados; los formatos pdf y excel. Se pueden enviar desde y hasta (AAAA-MM-DD). Devuelve 200 con el archivo PDF o XLSX. La generación se registra en bitácora.

## Usuarios

Todas las rutas requieren GESTIONAR_USUARIOS.

| Método y ruta | Datos | Respuesta correcta |
|---|---|---|
| GET `/usuarios` | buscar (opcional, nombre o correo) | 200, lista sin contraseñas |
| POST `/usuarios` | nombre, correo, rol, clave | 201, mensaje |
| PUT `/usuarios/{id}` | nombre, correo, rol, clave opcional | 200, mensaje |
| PATCH `/usuarios/{id}/estado` | activo (booleano) | 200, mensaje |

```json
{"nombre":"Usuario de prueba","correo":"api@example.com","rol":3,"clave":"Prueba123"}
```

Consultar roles en `/catalogos` antes de registrar. Para conservar la contraseña al modificar, omitir clave. Para desactivar enviar `{"activo":false}`. Se conserva la protección del último administrador y de la cuenta de demostración.

## Respaldos

Todas las rutas requieren GESTIONAR_RESPALDOS.

| Método y ruta | Datos | Respuesta correcta |
|---|---|---|
| GET `/respaldos` | Sin parámetros | 200, archivos, frecuencia y aviso |
| POST `/respaldos` | Sin cuerpo | 201, nombre del archivo y mensaje |
| PUT `/respaldos/frecuencia` | `{"dias":7}` | 200, mensaje |
| POST `/respaldos/restaurar` | nombre del archivo y confirmar | 200, mensaje; sesión cerrada |
| GET `/respaldos/descargar` | nombre del archivo | 200, archivo SQL |

La frecuencia admite de 1 a 7 días. Para restaurar se debe enviar el nombre exacto obtenido del listado y `"confirmar":"RESTAURAR"`. La restauración reemplaza los datos de la base configurada; realizar las pruebas únicamente en una base de pruebas.

## Bitácora y catálogos

GET `/bitacora` requiere CONSULTAR_BITACORA. Admite usuario, desde y hasta como parámetros opcionales y devuelve 200 con los registros filtrados. No permite modificarlos.

GET `/catalogos` requiere autenticación y permisos de inventario, registro o edición de productos, movimientos o gestión de usuarios. Devuelve 200 con categorías y proveedores (listas de textos con el formato ID - nombre) o roles, según los permisos de la cuenta.

## Respuestas de error

| Código | Significado |
|---|---|
| 400 | Datos o parámetros inválidos |
| 401 | Credenciales incorrectas o sesión no vigente |
| 403 | Permiso insuficiente o token CSRF inválido |
| 404 | Producto o usuario no encontrado en las operaciones por ID |
| 409 | Registro duplicado, referencias asociadas o conflicto de estado |
| 500 | Error de base de datos o archivo |
| 503 | No se pudo comprobar el acceso o la sesión |

Los errores controlados devuelven un objeto JSON con el campo mensaje. Las respuestas de descarga contienen el archivo solicitado.
