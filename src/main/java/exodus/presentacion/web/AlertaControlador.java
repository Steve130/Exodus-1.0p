package exodus.presentacion.web;

import exodus.aplicacion.ServicioAlertas;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.SQLException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AlertaControlador {
    private final ServicioAlertas alertas;

    public AlertaControlador(ServicioAlertas alertas) {
        this.alertas = alertas;
    }

    @GetMapping("/alertas")
    public String consultar(HttpServletRequest solicitud, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        String estado = "cerradas".equals(solicitud.getParameter("estado")) ? "CERRADA" : "ACTIVA";
        try {
            solicitud.setAttribute("alertas", alertas.listar(estado));
            solicitud.setAttribute("estadoAlertas", estado);
            return "alertas";
        } catch (SQLException error) {
            respuesta.setStatus(500);
            solicitud.setAttribute("error", "No se pudieron consultar las alertas. Revise la conexión.");
            return "error";
        }
    }
}
