package exodus.dominio;

import java.time.LocalDateTime;

public record RegistroBitacora(long id, String accion, LocalDateTime fecha, String usuario) { }
