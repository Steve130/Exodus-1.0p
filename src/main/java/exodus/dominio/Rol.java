package exodus.dominio;

import java.util.List;

public record Rol(long id, String nombre, List<String> permisos) { }
