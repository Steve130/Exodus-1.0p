package exodus.dominio;

public record Usuario(long id, String nombre, String correo, long idRol, String rol,
        boolean activo, boolean demostracion) { }
