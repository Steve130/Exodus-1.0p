package exodus.presentacion.web;

import exodus.aplicacion.ServicioBitacora;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.SQLException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class BitacoraControlador {
    private final ServicioBitacora servicio;

    public BitacoraControlador(ServicioBitacora servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/bitacora")
    public String consultar(HttpServletRequest solicitud, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        try {
            var rango = exodus.dominio.RangoFechas.leer(solicitud.getParameter("desde"), solicitud.getParameter("hasta"));
            String usuario = java.util.Objects.toString(solicitud.getParameter("usuario"), "").strip().toLowerCase(java.util.Locale.ROOT);
            solicitud.setAttribute("registros", servicio.listar().stream()
                    .filter(r -> rango.contiene(r.fecha().toLocalDate())
                            && r.usuario().toLowerCase(java.util.Locale.ROOT).contains(usuario)).toList());
            return "bitacora";
        } catch (IllegalArgumentException error) {
            respuesta.setStatus(400);
            solicitud.setAttribute("error", error.getMessage());
            return "error";
        } catch (SQLException error) {
            respuesta.setStatus(500);
            solicitud.setAttribute("error", "No se pudo consultar la bitácora.");
            return "error";
        }
    }
}
