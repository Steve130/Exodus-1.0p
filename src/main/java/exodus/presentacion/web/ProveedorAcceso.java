package exodus.presentacion.web;

import exodus.aplicacion.ServicioAcceso;
import java.sql.SQLException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

@Component
public class ProveedorAcceso implements AuthenticationProvider {
    private final ServicioAcceso servicio;

    public ProveedorAcceso(ServicioAcceso servicio) {
        this.servicio = servicio;
    }

    @Override
    public Authentication authenticate(Authentication autenticacion) {
        if (!(autenticacion.getCredentials() instanceof String clave)) {
            throw new BadCredentialsException("No se pudo iniciar sesión.");
        }
        try {
            ServicioAcceso.Acceso acceso = servicio.autenticar(autenticacion.getName(), clave)
                    .orElseThrow(() -> new BadCredentialsException("No se pudo iniciar sesión."));
            // El prefijo ROLE_ permite consultar los permisos desde las vistas con isUserInRole.
            var permisos = acceso.permisos().stream()
                    .map(permiso -> new SimpleGrantedAuthority("ROLE_" + permiso)).toList();
            return UsernamePasswordAuthenticationToken.authenticated(acceso.usuario(), null, permisos);
        } catch (SQLException error) {
            throw new AuthenticationServiceException("No se pudo comprobar el acceso.", error);
        }
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
    }
}
