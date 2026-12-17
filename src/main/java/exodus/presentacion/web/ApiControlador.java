package exodus.presentacion.web;

import exodus.aplicacion.*;
import exodus.dominio.*;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ApiControlador {
    private final ServicioProductos productos;
    private final ServicioMovimientos movimientos;
    private final ServicioAlertas alertas;
    private final ServicioReportes reportes;
    private final ServicioUsuarios usuarios;
    private final ServicioRespaldos respaldos;
    private final ServicioBitacora bitacora;

    public ApiControlador(ServicioProductos productos, ServicioMovimientos movimientos,
            ServicioAlertas alertas, ServicioReportes reportes, ServicioUsuarios usuarios,
            ServicioRespaldos respaldos, ServicioBitacora bitacora) {
        this.productos = productos;
        this.movimientos = movimientos;
        this.alertas = alertas;
        this.reportes = reportes;
        this.usuarios = usuarios;
        this.respaldos = respaldos;
        this.bitacora = bitacora;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(HttpServletRequest solicitud) {
        CsrfToken token = (CsrfToken) solicitud.getAttribute(CsrfToken.class.getName());
        return Map.of("token", token.getToken(), "encabezado", token.getHeaderName());
    }

    // Producto utiliza métodos obtener, por eso se definen explícitamente los campos de la respuesta.
    public record DatosProducto(long id, String codigo, String nombre, BigDecimal precio,
            int cantidad, int minimo, long categoria, long proveedor, boolean stockBajo) {
        static DatosProducto de(Producto p) {
            return new DatosProducto(p.obtenerIdProducto(), p.obtenerCodigo(), p.obtenerNombre(),
                    p.obtenerPrecio(), p.obtenerStockActual(), p.obtenerStockMinimo(),
                    p.obtenerIdCategoria(), p.obtenerIdProveedor(), p.tieneStockBajo());
        }
    }

    public record SolicitudProducto(String codigo, String nombre, BigDecimal precio,
            Integer cantidad, Integer minimo, Long categoria, Long proveedor) {
        Producto leer(long id, int stock) {
            if (minimo == null || categoria == null || proveedor == null) {
                throw new IllegalArgumentException("Complete los datos del producto.");
            }
            return new Producto(id, codigo, nombre, precio, stock, minimo, categoria, proveedor);
        }
    }

    @GetMapping("/inventario")
    public List<DatosProducto> inventario(@RequestParam(defaultValue = "") String buscar,
            @RequestParam(required = false) Long categoria, @RequestParam(defaultValue = "") String estado,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta) throws SQLException {
        if (!List.of("", "bajo", "disponible").contains(estado)) {
            throw new IllegalArgumentException("Estado de inventario no válido.");
        }
        String texto = buscar.strip().toLowerCase(Locale.ROOT);
        return productos.listarProductos(RangoFechas.leer(desde, hasta)).stream()
                .filter(p -> (p.obtenerCodigo().toLowerCase(Locale.ROOT).contains(texto)
                        || p.obtenerNombre().toLowerCase(Locale.ROOT).contains(texto))
                        && (categoria == null || categoria == p.obtenerIdCategoria())
                        && (estado.isEmpty() || (estado.equals("bajo") == p.tieneStockBajo())))
                .map(DatosProducto::de).toList();
    }

    @GetMapping("/productos/{id}")
    public DatosProducto producto(@PathVariable long id) throws SQLException {
        return DatosProducto.de(buscarProducto(id));
    }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> registrarProducto(@RequestBody SolicitudProducto datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        if (datos.cantidad() == null) throw new IllegalArgumentException("Ingrese la cantidad inicial.");
        long id = productos.registrarProducto(datos.leer(0, datos.cantidad()), usuario.id());
        return Map.of("id", id, "mensaje", "Producto registrado correctamente.");
    }

    @PutMapping("/productos/{id}")
    public Map<String, String> modificarProducto(@PathVariable long id, @RequestBody SolicitudProducto datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        Producto anterior = buscarProducto(id);
        if (!productos.actualizarProducto(datos.leer(id, anterior.obtenerStockActual()), usuario.id())) {
            throw noEncontrado();
        }
        return mensaje("Producto actualizado correctamente.");
    }

    @DeleteMapping("/productos/{id}")
    public Map<String, String> eliminarProducto(@PathVariable long id,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        if (id <= 0 || !productos.eliminarProducto(id, usuario.id())) throw noEncontrado();
        return mensaje("Producto eliminado correctamente.");
    }

    private Producto buscarProducto(long id) throws SQLException {
        return productos.buscarProducto(id).orElseThrow(ApiControlador::noEncontrado);
    }

    @GetMapping("/movimientos")
    public List<MovimientoRegistrado> movimientos() throws SQLException {
        return movimientos.listarMovimientos();
    }

    public record SolicitudMovimiento(long producto, String tipo, int cantidad, String motivo,
            LocalDate fecha, Long proveedor) { }

    @PostMapping("/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> registrarMovimiento(@RequestBody SolicitudMovimiento datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        boolean entrada = "ENTRADA".equals(datos.tipo());
        if (entrada && (datos.fecha() == null || datos.proveedor() == null)) {
            throw new IllegalArgumentException("Ingrese la fecha y el proveedor de la entrada.");
        }
        movimientos.registrar(new Movimiento(datos.producto(), datos.tipo(), datos.cantidad(), datos.motivo(),
                entrada ? datos.fecha() : null, entrada ? datos.proveedor() : null), usuario.id());
        return mensaje("Movimiento registrado correctamente.");
    }

    @GetMapping("/alertas")
    public List<AlertaRegistrada> alertas(@RequestParam(defaultValue = "ACTIVA") String estado) throws SQLException {
        return alertas.listar(estado);
    }

    @GetMapping("/reportes")
    public ResponseEntity<byte[]> reporte(@RequestParam String tipo, @RequestParam String formato,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException, IOException {
        var rango = RangoFechas.leer(desde, hasta);
        boolean pdf = "pdf".equals(formato);
        if (!pdf && !"excel".equals(formato)) throw new IllegalArgumentException("Formato no válido.");
        byte[] archivo = pdf ? reportes.generarPdf(tipo, rango) : reportes.generarExcel(tipo, rango);
        bitacora.registrar("Reporte de " + tipo + " generado en " + formato.toUpperCase(Locale.ROOT) + ".", usuario.id());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(pdf ? "application/pdf"
                : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header("Content-Disposition", "attachment; filename=\"reporte-" + tipo + (pdf ? ".pdf" : ".xlsx") + "\"")
                .body(archivo);
    }

    @GetMapping("/usuarios")
    public List<Usuario> usuarios(@RequestParam(defaultValue = "") String buscar) throws SQLException {
        return usuarios.listar(buscar);
    }

    public record SolicitudUsuario(String nombre, String correo, long rol, String clave) { }
    public record EstadoUsuario(Boolean activo) { }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> registrarUsuario(@RequestBody SolicitudUsuario datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        guardarUsuario(0, datos, usuario);
        return mensaje("Usuario registrado correctamente.");
    }

    @PutMapping("/usuarios/{id}")
    public Map<String, String> modificarUsuario(@PathVariable long id, @RequestBody SolicitudUsuario datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        if (id <= 0 || usuarios.buscar(id).isEmpty()) throw noEncontrado();
        guardarUsuario(id, datos, usuario);
        return mensaje("Usuario actualizado correctamente.");
    }

    private void guardarUsuario(long id, SolicitudUsuario datos, UsuarioSesion usuario) throws SQLException {
        if (datos.nombre() == null || datos.correo() == null) throw new IllegalArgumentException("Complete los datos del usuario.");
        usuarios.guardar(usuario, id, datos.nombre(), datos.correo(), datos.rol(), datos.clave() == null ? "" : datos.clave());
    }

    @PatchMapping("/usuarios/{id}/estado")
    public Map<String, String> cambiarEstado(@PathVariable long id, @RequestBody EstadoUsuario datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws SQLException {
        if (datos.activo() == null) throw new IllegalArgumentException("Indique el estado de la cuenta.");
        if (id <= 0 || usuarios.buscar(id).isEmpty()) throw noEncontrado();
        usuarios.cambiarEstado(usuario, id, datos.activo());
        return mensaje("Estado actualizado correctamente.");
    }

    @GetMapping("/respaldos")
    public Map<String, Object> respaldos() throws IOException {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("archivos", respaldos.listar());
        datos.put("frecuencia", respaldos.frecuencia());
        datos.put("aviso", respaldos.avisoAutomatico());
        return datos;
    }

    @PostMapping("/respaldos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> generarRespaldo(@AuthenticationPrincipal UsuarioSesion usuario) throws IOException, SQLException {
        return Map.of("nombre", respaldos.generar(usuario.id()), "mensaje", "Respaldo generado correctamente.");
    }

    public record Frecuencia(int dias) { }
    public record Restauracion(String nombre, String confirmar) { }

    @PutMapping("/respaldos/frecuencia")
    public Map<String, String> frecuencia(@RequestBody Frecuencia datos,
            @AuthenticationPrincipal UsuarioSesion usuario) throws IOException, SQLException {
        respaldos.configurarFrecuencia(datos.dias(), usuario.id());
        return mensaje("Frecuencia actualizada correctamente.");
    }

    @PostMapping("/respaldos/restaurar")
    public Map<String, String> restaurar(@RequestBody Restauracion datos, @AuthenticationPrincipal UsuarioSesion usuario,
            HttpServletRequest solicitud) throws IOException, SQLException {
        if (!"RESTAURAR".equals(datos.confirmar()) || datos.nombre() == null) {
            throw new IllegalArgumentException("Confirme la restauración.");
        }
        respaldos.restaurar(datos.nombre(), usuario.id());
        solicitud.getSession().invalidate();
        SecurityContextHolder.clearContext();
        return mensaje("Respaldo restaurado. Inicie sesión nuevamente.");
    }

    @GetMapping("/respaldos/descargar")
    public ResponseEntity<FileSystemResource> descargar(@RequestParam String nombre) throws IOException {
        var archivo = respaldos.archivo(nombre);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", "attachment; filename=\"" + archivo.getFileName() + "\"")
                .contentLength(Files.size(archivo)).body(new FileSystemResource(archivo));
    }

    @GetMapping("/bitacora")
    public List<RegistroBitacora> bitacora(@RequestParam(defaultValue = "") String usuario,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta) throws SQLException {
        var rango = RangoFechas.leer(desde, hasta);
        String texto = usuario.strip().toLowerCase(Locale.ROOT);
        return bitacora.listar().stream().filter(r -> rango.contiene(r.fecha().toLocalDate())
                && r.usuario().toLowerCase(Locale.ROOT).contains(texto)).toList();
    }

    @GetMapping("/catalogos")
    public Map<String, Object> catalogos(HttpServletRequest solicitud) throws SQLException {
        Map<String, Object> datos = new LinkedHashMap<>();
        if (solicitud.isUserInRole("CONSULTAR_INVENTARIO") || solicitud.isUserInRole("REGISTRAR_PRODUCTOS")
                || solicitud.isUserInRole("EDITAR_PRODUCTOS") || solicitud.isUserInRole("REGISTRAR_MOVIMIENTOS")) {
            datos.put("categorias", productos.listarCategorias());
            datos.put("proveedores", productos.listarProveedores());
        }
        if (solicitud.isUserInRole("GESTIONAR_USUARIOS")) datos.put("roles", usuarios.listarRoles());
        if (datos.isEmpty()) throw new SecurityException("No tiene permiso para consultar catálogos.");
        return datos;
    }

    private static ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado.");
    }

    private static Map<String, String> mensaje(String texto) {
        return Map.of("mensaje", texto);
    }
}
