package exodus.dominio;

import java.time.LocalDateTime;

public record AlertaRegistrada(long idAlerta, long idProducto, String codigo, String producto,
        int stockActual, int stockMinimo, LocalDateTime fecha, String estado) { }
