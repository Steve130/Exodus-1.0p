package exodus.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Producto {
    private final long idProducto;
    private final String codigo;
    private final String nombre;
    private final BigDecimal precio;
    private final int stockActual;
    private final int stockMinimo;
    private final long idCategoria;
    private final long idProveedor;

    public Producto(long idProducto, String codigo, String nombre, BigDecimal precio,
                    int stockActual, int stockMinimo, long idCategoria, long idProveedor) {
        if (idProducto < 0 || codigo == null || codigo.isBlank() || codigo.strip().length() > 30
                || nombre == null || nombre.isBlank() || nombre.strip().length() > 120) {
            throw new IllegalArgumentException("El código y el nombre deben ser válidos.");
        }
        if (precio == null || precio.signum() < 0 || precio.compareTo(new BigDecimal("9999999999.99")) > 0
                || precio.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("El precio debe ser positivo o cero y tener máximo dos decimales.");
        }
        if (stockActual < 0 || stockMinimo < 0 || idCategoria <= 0 || idProveedor <= 0) {
            throw new IllegalArgumentException("Verifique las cantidades, la categoría y el proveedor.");
        }
        this.idProducto = idProducto;
        this.codigo = codigo.strip();
        this.nombre = nombre.strip();
        this.precio = precio.setScale(2, RoundingMode.UNNECESSARY);
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.idCategoria = idCategoria;
        this.idProveedor = idProveedor;
    }

    public long obtenerIdProducto() { return idProducto; }
    public String obtenerCodigo() { return codigo; }
    public String obtenerNombre() { return nombre; }
    public BigDecimal obtenerPrecio() { return precio; }
    public int obtenerStockActual() { return stockActual; }
    public int obtenerStockMinimo() { return stockMinimo; }
    public long obtenerIdCategoria() { return idCategoria; }
    public long obtenerIdProveedor() { return idProveedor; }

    public boolean tieneStockBajo() {
        return stockActual <= stockMinimo;
    }
}
