package exodus.presentacion.web;

import exodus.aplicacion.ServicioRespaldos;
import exodus.dominio.UsuarioSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RespaldoControlador {
    private final ServicioRespaldos servicio;

    public RespaldoControlador(ServicioRespaldos servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/respaldos")
    public String consultar(HttpServletRequest solicitud, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        try {
            solicitud.setAttribute("respaldos", servicio.listar());
            solicitud.setAttribute("avisoAutomatico", servicio.avisoAutomatico());
            solicitud.setAttribute("frecuencia", servicio.frecuencia());
            return "respaldos";
        } catch (IOException error) {
            return error(solicitud, respuesta, "No se pudieron consultar los respaldos.");
        }
    }

    @PostMapping("/respaldos")
    public String guardar(@RequestParam String accion, @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String confirmar,
            @RequestParam(required = false) String frecuencia, Authentication autenticacion,
            HttpServletRequest solicitud, HttpServletResponse respuesta,
            RedirectAttributes atributos) {
        if (!(autenticacion.getPrincipal() instanceof UsuarioSesion usuario)) {
            respuesta.setStatus(403);
            solicitud.setAttribute("error", "Usuario no autorizado.");
            return "error";
        }
        try {
            if ("configurar".equals(accion)) {
                int dias = Integer.parseInt(frecuencia);
                servicio.configurarFrecuencia(dias, usuario.id());
                atributos.addFlashAttribute("mensaje",
                        "Frecuencia de respaldo actualizada correctamente: "
                        + dias + (dias == 1 ? " día." : " días."));
            } else if ("generar".equals(accion)) {
                servicio.generar(usuario.id());
                atributos.addFlashAttribute("mensaje", "Respaldo generado correctamente.");
            } else if ("restaurar".equals(accion) && "RESTAURAR".equals(confirmar)) {
                servicio.restaurar(nombre, usuario.id());
                solicitud.getSession().invalidate();
                return "redirect:/acceso";
            } else {
                respuesta.setStatus(400);
                solicitud.setAttribute("error", "Operación no confirmada.");
                return "error";
            }
            return "redirect:/respaldos";
        } catch (IllegalArgumentException error) {
            respuesta.setStatus(400);
            solicitud.setAttribute("error", "configurar".equals(accion)
                    ? "La frecuencia debe estar entre 1 y 7 días."
                    : "Los datos de la operación no son válidos.");
            return "error";
        } catch (IOException | SQLException error) {
            return error(solicitud, respuesta, "No se completó la operación. Si intentó restaurar, revise la base y el respaldo previo antes de continuar.");
        }
    }

    @GetMapping("/respaldos/descargar")
    public String descargar(@RequestParam String nombre, HttpServletRequest solicitud, HttpServletResponse respuesta) {
        try {
            var archivo = servicio.archivo(nombre);
            respuesta.setHeader("Cache-Control", "no-store");
            respuesta.setContentType("application/octet-stream");
            respuesta.setHeader("Content-Disposition", "attachment; filename=\"" + nombre + "\"");
            respuesta.setContentLengthLong(Files.size(archivo));
            Files.copy(archivo, respuesta.getOutputStream());
            return null;
        } catch (IOException error) {
            if (respuesta.isCommitted()) {
                return null;
            }
            respuesta.reset();
            return error(solicitud, respuesta, "No se pudo descargar el respaldo.");
        }
    }

    private String error(HttpServletRequest solicitud, HttpServletResponse respuesta, String mensaje) {
        respuesta.setStatus(500);
        solicitud.setAttribute("error", mensaje);
        return "error";
    }
}
