package exodus.presentacion.web;

import exodus.aplicacion.ServicioProductos;
import exodus.dominio.Producto;
import exodus.dominio.UsuarioSesion;
import org.springframework.security.core.Authentication;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class ProductoControlador {
    private final ServicioProductos servicio;

    public ProductoControlador(ServicioProductos servicio) {
        this.servicio = servicio;
    }

    @GetMapping({"/productos", "/inventario"})
    public String consultar(HttpServletRequest solicitud, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        try {
            String accion = parametro(solicitud, "accion");
            if (accion.equals("nuevo") || accion.equals("editar")) {
                String permiso = accion.equals("nuevo") ? "REGISTRAR_PRODUCTOS" : "EDITAR_PRODUCTOS";
                if (!solicitud.isUserInRole(permiso)) {
                    return mostrarError(solicitud, respuesta, 403, "No tiene permiso para realizar esta operación.");
                }
                Producto producto = null;
                if (accion.equals("editar")) {
                    producto = servicio.buscarProducto(id(solicitud)).orElse(null);
                    if (producto == null) {
                        return mostrarError(solicitud, respuesta, 404, "Producto no encontrado.");
                    }
                }
                solicitud.setAttribute("producto", producto);
                cargarCatalogos(solicitud);
                return "producto";
            }
            var rango = exodus.dominio.RangoFechas.leer(parametro(solicitud, "desde"), parametro(solicitud, "hasta"));
            List<Producto> productos = servicio.listarProductos();
            var idsFecha = rango.activo() ? servicio.listarProductos(rango).stream()
                    .map(Producto::obtenerIdProducto).collect(java.util.stream.Collectors.toSet()) : java.util.Set.<Long>of();
            String buscar = parametro(solicitud, "buscar");
            String categoria = parametro(solicitud, "categoria");
            String estado = parametro(solicitud, "estado");
            String texto = buscar.toLowerCase(Locale.ROOT);
            List<Producto> visibles = productos.stream().filter(p ->
                    (p.obtenerCodigo().toLowerCase(Locale.ROOT).contains(texto)
                    || p.obtenerNombre().toLowerCase(Locale.ROOT).contains(texto))
                    && (!rango.activo() || idsFecha.contains(p.obtenerIdProducto()))
                    && (categoria.isEmpty() || categoria.equals(Long.toString(p.obtenerIdCategoria())))
                    && (estado.isEmpty() || (estado.equals("bajo") && p.tieneStockBajo())
                    || (estado.equals("disponible") && !p.tieneStockBajo()))).toList();
            solicitud.setAttribute("productos", visibles);
            solicitud.setAttribute("total", productos.size());
            long unidades = 0;
            long bajos = 0;

            for (Producto producto : productos) {
                unidades += producto.obtenerStockActual();

                if (producto.tieneStockBajo()) {
                    bajos++;
                }
            }

            solicitud.setAttribute("unidades", unidades);
            solicitud.setAttribute("bajos", bajos);
            cargarCatalogos(solicitud);
            String mensaje = switch (parametro(solicitud, "resultado")) {
                case "registrado" -> "Producto registrado correctamente.";
                case "actualizado" -> "Producto actualizado correctamente.";
                case "eliminado" -> "Producto eliminado correctamente.";
                default -> "";
            };
            solicitud.setAttribute("mensaje", mensaje);
            return "inventario";
        } catch (IllegalArgumentException e) {
            return mostrarError(solicitud, respuesta, 400, "Verifique los datos ingresados.");
        } catch (SQLException e) {
            return mostrarError(solicitud, respuesta, 500, "No se pudo consultar la base de datos. Verifique la conexión.");
        }
    }

    @PostMapping("/productos")
    public String guardar(HttpServletRequest solicitud, HttpServletResponse respuesta, Authentication autenticacion) {
        if (!(autenticacion.getPrincipal() instanceof UsuarioSesion usuario)) {
            return mostrarError(solicitud, respuesta, 403, "No se pudo identificar al usuario de la sesión.");
        }
        String accion = parametro(solicitud, "accion");
        String permiso = switch (accion) {
            case "registrar" -> "REGISTRAR_PRODUCTOS";
            case "actualizar" -> "EDITAR_PRODUCTOS";
            case "eliminar" -> "ELIMINAR_PRODUCTOS";
            default -> "";
        };
        if (permiso.isEmpty() || !solicitud.isUserInRole(permiso)) {
            return mostrarError(solicitud, respuesta, 403, "No tiene permiso para realizar esta operación.");
        }
        try {
            String resultado;
            switch (accion) {
                case "registrar" -> {
                    servicio.registrarProducto(leerProducto(solicitud, 0,
                            Integer.parseInt(parametro(solicitud, "cantidad"))), usuario.id());
                    resultado = "registrado";
                }
                case "actualizar" -> {
                    long identificador = id(solicitud);
                    Producto anterior = servicio.buscarProducto(identificador).orElse(null);
                    if (anterior == null || !servicio.actualizarProducto(
                            leerProducto(solicitud, identificador, anterior.obtenerStockActual()), usuario.id())) {
                        return mostrarError(solicitud, respuesta, 404, "Producto no encontrado.");
                    }
                    resultado = "actualizado";
                }
                case "eliminar" -> {
                    if (!servicio.eliminarProducto(id(solicitud), usuario.id())) {
                        return mostrarError(solicitud, respuesta, 404, "Producto no encontrado.");
                    }
                    resultado = "eliminado";
                }
                default -> {
                    return mostrarError(solicitud, respuesta, 400, "Operación no válida.");
                }
            }
            // Después de guardar, se vuelve al inventario para evitar repetir el envío del formulario.
            return "redirect:/productos?resultado=" + resultado;
        } catch (IllegalArgumentException e) {
            return mostrarError(solicitud, respuesta, 400, "Verifique el código, nombre, precio y cantidades del producto.");
        } catch (SQLException e) {
            String mensaje = switch (e.getErrorCode()) {
                case 1062 -> "Ya existe un producto con ese código.";
                case 1451 -> "No se puede eliminar un producto con movimientos o alertas asociados.";
                case 1452 -> "Seleccione una categoría y un proveedor existentes.";
                default -> "No se pudo completar la operación. Verifique la conexión.";
            };
            return mostrarError(solicitud, respuesta, e.getErrorCode() == 1062 || e.getErrorCode() == 1451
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

    private String mostrarError(HttpServletRequest solicitud, HttpServletResponse respuesta, int estado, String mensaje) {
        respuesta.setStatus(estado);
        solicitud.setAttribute("error", mensaje);
        return "error";
    }
}
