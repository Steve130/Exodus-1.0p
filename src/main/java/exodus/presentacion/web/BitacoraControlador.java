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
            solicitud.setAttribute("registros", servicio.listar());
            return "bitacora";
        } catch (SQLException error) {
            respuesta.setStatus(500);
            solicitud.setAttribute("error", "No se pudo consultar la bitácora.");
            return "error";
        }
    }
}
