package exodus.presentacion.web;

import exodus.aplicacion.ServicioProductos;
import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@WebServlet("/productos")
public class ProductoServlet extends HttpServlet {
    private ServicioProductos servicio;

    @Override
    public void init() throws ServletException {
        String url = System.getenv("EXODUS_DB_URL");
        String usuario = System.getenv("EXODUS_DB_USER");
        String clave = System.getenv("EXODUS_DB_PASSWORD");
        if (url == null || usuario == null || clave == null) {
            throw new ServletException("Configure las variables de conexión antes de iniciar Tomcat.");
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ServletException("No se encontró el conector de MySQL.", e);
        }
        servicio = new ServicioProductos(new ConexionMySql(url, usuario, clave));
    }

    @Override
    protected void doGet(HttpServletRequest solicitud, HttpServletResponse respuesta)
            throws ServletException, IOException {
        solicitud.setCharacterEncoding("UTF-8");
        respuesta.setHeader("Cache-Control", "no-store");
        if (solicitud.getSession().getAttribute("token") == null) {
            solicitud.getSession().setAttribute("token", UUID.randomUUID().toString());
        }
        try {
            String accion = parametro(solicitud, "accion");
            if (accion.equals("nuevo") || accion.equals("editar")) {
                Producto producto = null;
                if (accion.equals("editar")) {
                    producto = servicio.buscarProducto(id(solicitud)).orElse(null);
                    if (producto == null) {
                        mostrarError(solicitud, respuesta, 404, "Producto no encontrado.");
                        return;
                    }
                }
                solicitud.setAttribute("producto", producto);
                cargarCatalogos(solicitud);
                solicitud.getRequestDispatcher("/WEB-INF/vistas/producto.jsp").forward(solicitud, respuesta);
                return;
            }
            List<Producto> productos = servicio.listarProductos();
            String buscar = parametro(solicitud, "buscar");
            String categoria = parametro(solicitud, "categoria");
            String estado = parametro(solicitud, "estado");
            String texto = buscar.toLowerCase(Locale.ROOT);
            List<Producto> visibles = productos.stream().filter(p ->
                    (p.obtenerCodigo().toLowerCase(Locale.ROOT).contains(texto)
                    || p.obtenerNombre().toLowerCase(Locale.ROOT).contains(texto))
                    && (categoria.isEmpty() || categoria.equals(Long.toString(p.obtenerIdCategoria())))
                    && (estado.isEmpty() || (estado.equals("bajo") && p.tieneStockBajo())
                    || (estado.equals("disponible") && !p.tieneStockBajo()))).toList();
            solicitud.setAttribute("productos", visibles);
            solicitud.setAttribute("total", productos.size());
            solicitud.setAttribute("unidades", productos.stream().mapToLong(Producto::obtenerStockActual).sum());
            solicitud.setAttribute("bajos", productos.stream().filter(Producto::tieneStockBajo).count());
            cargarCatalogos(solicitud);
            String mensaje = switch (parametro(solicitud, "resultado")) {
                case "registrado" -> "Producto registrado correctamente.";
                case "actualizado" -> "Producto actualizado correctamente.";
                case "eliminado" -> "Producto eliminado correctamente.";
                default -> "";
            };
            solicitud.setAttribute("mensaje", mensaje);
            solicitud.getRequestDispatcher("/WEB-INF/vistas/inventario.jsp").forward(solicitud, respuesta);
        } catch (IllegalArgumentException e) {
            mostrarError(solicitud, respuesta, 400, "Verifique los datos ingresados.");
        } catch (SQLException e) {
            mostrarError(solicitud, respuesta, 500, "No se pudo consultar la base de datos. Verifique la conexión.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest solicitud, HttpServletResponse respuesta)
            throws ServletException, IOException {
        solicitud.setCharacterEncoding("UTF-8");
        var sesion = solicitud.getSession(false);
        if (sesion == null || sesion.getAttribute("token") == null
                || !sesion.getAttribute("token").equals(solicitud.getParameter("token"))) {
            mostrarError(solicitud, respuesta, 403, "La solicitud no es válida. Vuelva al inventario.");
            return;
        }
        String accion = parametro(solicitud, "accion");
        try {
            String resultado;
            switch (accion) {
                case "registrar" -> {
                    servicio.registrarProducto(leerProducto(solicitud, 0,
                            Integer.parseInt(parametro(solicitud, "cantidad"))));
                    resultado = "registrado";
                }
                case "actualizar" -> {
                    long identificador = id(solicitud);
                    Producto anterior = servicio.buscarProducto(identificador).orElse(null);
                    if (anterior == null || !servicio.actualizarProducto(
                            leerProducto(solicitud, identificador, anterior.obtenerStockActual()))) {
                        mostrarError(solicitud, respuesta, 404, "Producto no encontrado.");
                        return;
                    }
                    resultado = "actualizado";
                }
                case "eliminar" -> {
                    if (!servicio.eliminarProducto(id(solicitud))) {
                        mostrarError(solicitud, respuesta, 404, "Producto no encontrado.");
                        return;
                    }
                    resultado = "eliminado";
                }
                default -> {
                    mostrarError(solicitud, respuesta, 400, "Operación no válida.");
                    return;
                }
            }
            // Después de guardar, se vuelve al inventario para evitar repetir el envío del formulario.
            respuesta.sendRedirect(solicitud.getContextPath() + "/productos?resultado=" + resultado);
        } catch (IllegalArgumentException e) {
            mostrarError(solicitud, respuesta, 400, "Verifique el código, nombre, precio y cantidades del producto.");
        } catch (SQLException e) {
            String mensaje = switch (e.getErrorCode()) {
                case 1062 -> "Ya existe un producto con ese código.";
                case 1451 -> "No se puede eliminar un producto con movimientos o alertas asociados.";
                case 1452 -> "Seleccione una categoría y un proveedor existentes.";
                default -> "No se pudo completar la operación. Verifique la conexión.";
            };
            mostrarError(solicitud, respuesta, e.getErrorCode() == 1062 || e.getErrorCode() == 1451
                    || e.getErrorCode() == 1452 ? 409 : 500, mensaje);
        }
    }

    private Producto leerProducto(HttpServletRequest solicitud, long id, int cantidad) {
        return new Producto(id, parametro(solicitud, "codigo"), parametro(solicitud, "nombre"),
                new BigDecimal(parametro(solicitud, "precio")), cantidad,
                Integer.parseInt(parametro(solicitud, "minimo")),
                Long.parseLong(parametro(solicitud, "categoria")),
                Long.parseLong(parametro(solicitud, "proveedor")));
    }

    private long id(HttpServletRequest solicitud) {
        long id = Long.parseLong(parametro(solicitud, "id"));
        if (id <= 0) {
            throw new IllegalArgumentException("ID no válido.");
        }
        return id;
    }

    private String parametro(HttpServletRequest solicitud, String nombre) {
        String valor = solicitud.getParameter(nombre);
        return valor == null ? "" : valor.strip();
    }

    private void cargarCatalogos(HttpServletRequest solicitud) throws SQLException {
        solicitud.setAttribute("categorias", servicio.listarCategorias());
        solicitud.setAttribute("proveedores", servicio.listarProveedores());
    }

    private void mostrarError(HttpServletRequest solicitud, HttpServletResponse respuesta, int estado, String mensaje)
            throws ServletException, IOException {
        respuesta.setStatus(estado);
        solicitud.setAttribute("error", mensaje);
        solicitud.getRequestDispatcher("/WEB-INF/vistas/error.jsp").forward(solicitud, respuesta);
    }
}
