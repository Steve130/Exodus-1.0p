package exodus.dominio;

import java.security.Principal;

public record UsuarioSesion(long id, String nombre, String correo, String rol, long version) implements Principal {
    @Override
    public String getName() {
        return correo;
    }
}
