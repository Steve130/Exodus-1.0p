package exodus.dominio;

public class Movimiento {
    private final long idProducto;
    private final String tipo;
    private final int cantidad;
    private final String motivo;
    private final java.time.LocalDate fecha;
    private final Long idProveedor;

    public Movimiento(long idProducto, String tipo, int cantidad, String motivo) {
        this(idProducto, tipo, cantidad, motivo, null, null);
    }

    public Movimiento(long idProducto, String tipo, int cantidad, String motivo,
            java.time.LocalDate fecha, Long idProveedor) {
        if (fecha != null && fecha.isAfter(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("La fecha del movimiento no puede ser futura.");
        }
        if (idProveedor != null && idProveedor <= 0) {
            throw new IllegalArgumentException("Seleccione un proveedor válido.");
        }
        this.fecha = fecha;
        this.idProveedor = idProveedor;
        if (idProducto <= 0 || cantidad <= 0) {
            throw new IllegalArgumentException("Seleccione un producto e ingrese una cantidad mayor a cero.");
        }
        if (!"ENTRADA".equals(tipo) && !"SALIDA".equals(tipo)) {
            throw new IllegalArgumentException("Seleccione entrada o salida.");
        }
        if ("SALIDA".equals(tipo) && !"Venta".equals(motivo)
                && !"Devolución".equals(motivo) && !"Ajuste".equals(motivo)) {
            throw new IllegalArgumentException("Seleccione el motivo de la salida.");
        }
        this.idProducto = idProducto;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.motivo = "SALIDA".equals(tipo) ? motivo : null;
    }

    public long obtenerIdProducto() { return idProducto; }
    public String obtenerTipo() { return tipo; }
    public int obtenerCantidad() { return cantidad; }
    public String obtenerMotivo() { return motivo; }

    public java.time.LocalDate obtenerFecha() { return fecha; }
    public Long obtenerIdProveedor() { return idProveedor; }

    public int calcularStock(int stockActual) {
        if (stockActual < 0) {
            throw new IllegalArgumentException("Las existencias del producto no son válidas.");
        }
        if ("SALIDA".equals(tipo)) {
            if (cantidad > stockActual) {
                throw new IllegalArgumentException("La cantidad supera las existencias disponibles.");
            }
            return stockActual - cantidad;
        }
        if (cantidad > Integer.MAX_VALUE - stockActual) {
            throw new IllegalArgumentException("La cantidad supera el límite de existencias.");
        }
        return stockActual + cantidad;
    }
}
