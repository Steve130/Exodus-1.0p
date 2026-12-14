package exodus.presentacion.web;

import exodus.dominio.UsuarioSesion;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccesoControlador {
    @GetMapping("/acceso")
    public String acceso() {
        return "acceso";
    }

    @GetMapping("/")
    public String inicio(HttpServletRequest solicitud, Authentication autenticacion) {
        if (solicitud.isUserInRole("CONSULTAR_INVENTARIO")) {
            return "redirect:/productos";
        }
        if (solicitud.isUserInRole("GESTIONAR_USUARIOS")) {
            return "redirect:/usuarios";
        }
        if (autenticacion.getPrincipal() instanceof UsuarioSesion usuario) {
            solicitud.setAttribute("nombreSesion", usuario.nombre());
            solicitud.setAttribute("rolSesion", usuario.rol());
        }
        return "inicio";
    }
}
