package exodus.dominio;

import java.time.LocalDateTime;

public record MovimientoRegistrado(long idMovimiento, String codigo, String producto,
        String tipo, int cantidad, LocalDateTime fecha, String usuario, String motivo, String proveedor) { }
