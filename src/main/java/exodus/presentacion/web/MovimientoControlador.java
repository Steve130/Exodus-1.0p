package exodus.presentacion.web;

import exodus.aplicacion.ServicioMovimientos;
import exodus.aplicacion.ServicioProductos;
import exodus.dominio.Movimiento;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.SQLException;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class MovimientoControlador {
    private final ServicioMovimientos movimientos;
    private final ServicioProductos productos;

    public MovimientoControlador(ServicioMovimientos movimientos, ServicioProductos productos) {
        this.movimientos = movimientos;
        this.productos = productos;
    }

    @GetMapping("/movimientos")
    public String consultar(HttpServletRequest solicitud, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        if (solicitud.getSession().getAttribute("token") == null) {
            solicitud.getSession().setAttribute("token", UUID.randomUUID().toString());
        }
        try {
            solicitud.setAttribute("productos", productos.listarProductos());
            solicitud.setAttribute("movimientos", movimientos.listarMovimientos());
            solicitud.setAttribute("mensaje", "registrado".equals(solicitud.getParameter("resultado"))
                    ? "Movimiento registrado correctamente." : "");
            return "movimientos";
        } catch (SQLException error) {
            return mostrarError(solicitud, respuesta, 500,
                    "No se pudieron consultar los movimientos. Revise la conexión y el script de movimientos.");
        }
    }

    @PostMapping("/movimientos")
    public String registrar(HttpServletRequest solicitud, HttpServletResponse respuesta) {
        var sesion = solicitud.getSession(false);
        // Se comprueba el token antes de aceptar los datos del formulario.
        if (sesion == null || sesion.getAttribute("token") == null
                || !sesion.getAttribute("token").equals(solicitud.getParameter("token"))) {
            return mostrarError(solicitud, respuesta, 403, "La solicitud no es válida. Vuelva a Movimientos.");
        }
        try {
            Movimiento movimiento = new Movimiento(Long.parseLong(parametro(solicitud, "producto")),
                    parametro(solicitud, "tipo"), Integer.parseInt(parametro(solicitud, "cantidad")),
                    parametro(solicitud, "motivo"));
            movimientos.registrar(movimiento);
            return "redirect:/movimientos?resultado=registrado";
        } catch (NumberFormatException error) {
            return mostrarError(solicitud, respuesta, 400, "Seleccione un producto e ingrese una cantidad entera válida.");
        } catch (IllegalArgumentException error) {
            return mostrarError(solicitud, respuesta, 400, error.getMessage());
        } catch (IllegalStateException error) {
            return mostrarError(solicitud, respuesta, 409, error.getMessage());
        } catch (SQLException error) {
            return mostrarError(solicitud, respuesta, 500, "No se pudo registrar el movimiento. Revise la base de datos.");
        }
    }

    private String parametro(HttpServletRequest solicitud, String nombre) {
        String valor = solicitud.getParameter(nombre);
        return valor == null ? "" : valor.strip();
    }

    private String mostrarError(HttpServletRequest solicitud, HttpServletResponse respuesta,
            int estado, String mensaje) {
        respuesta.setStatus(estado);
        solicitud.setAttribute("error", mensaje);
        solicitud.setAttribute("volverMovimientos", true);
        return "error";
    }
}
