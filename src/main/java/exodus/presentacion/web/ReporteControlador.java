package exodus.presentacion.web;

import exodus.aplicacion.ServicioBitacora;
import exodus.aplicacion.ServicioReportes;
import exodus.dominio.UsuarioSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ReporteControlador {
    private final ServicioReportes reportes;
    private final ServicioBitacora bitacora;

    public ReporteControlador(ServicioReportes reportes, ServicioBitacora bitacora) {
        this.reportes = reportes;
        this.bitacora = bitacora;
    }

    @GetMapping("/reportes")
    public String consultar(HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        return "reportes";
    }

    @GetMapping("/reportes/descargar")
    public String descargar(@RequestParam String tipo, @RequestParam String formato,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta,
            @AuthenticationPrincipal UsuarioSesion usuario, HttpServletRequest solicitud,
            HttpServletResponse respuesta) {
        try {
            var rango = exodus.dominio.RangoFechas.leer(desde, hasta);
            byte[] archivo;
            String extension;
            String contenido;

            switch (formato) {
                case "pdf" -> {
                    archivo = reportes.generarPdf(tipo, rango);
                    extension = "pdf";
                    contenido = "application/pdf";
                }
                case "excel" -> {
                    archivo = reportes.generarExcel(tipo, rango);
                    extension = "xlsx";
                    contenido = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                }
                default -> throw new IllegalArgumentException("Formato de reporte no válido.");
            }

            bitacora.registrar("Reporte de " + tipo + " generado en " + formato.toUpperCase() + ".", usuario.id());

            respuesta.setContentType(contenido);
            respuesta.setHeader("Cache-Control", "no-store");
            respuesta.setHeader("Content-Disposition",
                    "attachment; filename=\"reporte-" + tipo + "." + extension + "\"");
            respuesta.setContentLength(archivo.length);
            respuesta.getOutputStream().write(archivo);
            return null;

        } catch (IllegalArgumentException error) {
            respuesta.setStatus(400);
            solicitud.setAttribute("error", error.getMessage());
            return "error";
        } catch (SQLException | IOException error) {
            if (respuesta.isCommitted()) {
                return null;
            }
            respuesta.reset();
            respuesta.setStatus(500);
            solicitud.setAttribute("error", "No se pudo generar el reporte.");
            return "error";
        }
    }
}
