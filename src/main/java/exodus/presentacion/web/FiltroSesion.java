package exodus.presentacion.web;

import exodus.aplicacion.ServicioAcceso;
import exodus.dominio.UsuarioSesion;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class FiltroSesion extends OncePerRequestFilter {
    private final ServicioAcceso servicio;

    public FiltroSesion(ServicioAcceso servicio) {
        this.servicio = servicio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioSesion usuario) {
            var permisos = autenticacion.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                    .filter(p -> p.startsWith("ROLE_")).map(p -> p.substring(5)).sorted().toList();
            try {
                // Si se modificó la cuenta, se cierra la sesión anterior al volver a consultar el sistema.
                if (!servicio.sesionVigente(usuario, permisos)) {
                    SecurityContextHolder.clearContext();
                    var sesion = solicitud.getSession(false);
                    if (sesion != null) {
                        sesion.invalidate();
                    }
                    if (solicitud.getServletPath().startsWith("/api/")) {
                        SeguridadApi.mensaje(respuesta, 401, "La sesión ya no está vigente.");
                    } else {
                        respuesta.sendRedirect(solicitud.getContextPath() + "/acceso?sesion");
                    }
                    return;
                }
            } catch (SQLException error) {
                if (solicitud.getServletPath().startsWith("/api/")) {
                    SeguridadApi.mensaje(respuesta, 503, "No se pudo comprobar la sesión.");
                    return;
                }
                respuesta.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                respuesta.setContentType("text/plain;charset=UTF-8");
                respuesta.getWriter().write("No se pudo comprobar la sesión. Intenta nuevamente.");
                return;
            }
        }
        cadena.doFilter(solicitud, respuesta);
    }
}
