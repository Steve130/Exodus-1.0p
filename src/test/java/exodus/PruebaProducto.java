package exodus;

import exodus.dominio.Producto;
import java.math.BigDecimal;

public class PruebaProducto {
    public static void main(String[] args) {
        Producto producto = new Producto(0, " P-001 ", "Cuaderno A5", new BigDecimal("4500"), 4, 5, 1, 1);
        comprobar(producto.obtenerCodigo().equals("P-001"), "Código sin espacios externos");
        comprobar(producto.obtenerPrecio().equals(new BigDecimal("4500.00")), "Precio con dos decimales");
        comprobar(producto.tieneStockBajo(), "Stock inferior al mínimo");
        comprobar(new Producto(0, "P-002", "Bolígrafo", BigDecimal.ONE, 5, 5, 1, 1).tieneStockBajo(),
                "Stock igual al mínimo");
        comprobar(!new Producto(0, "P-002", "Bolígrafo", BigDecimal.ONE, 6, 5, 1, 1).tieneStockBajo(),
                "Stock superior al mínimo");
        comprobar(new Producto(0, "P-002", "Bolígrafo", BigDecimal.ONE, 0, 0, 1, 1).tieneStockBajo(),
                "Stock agotado con mínimo cero");
        rechazar(() -> new Producto(0, "", "Producto", BigDecimal.ONE, 0, 0, 1, 1), "Código vacío");
        rechazar(() -> new Producto(0, "P-003", "Producto", new BigDecimal("-1"), 0, 0, 1, 1), "Precio negativo");
        rechazar(() -> new Producto(0, "P-003", "Producto", new BigDecimal("1.001"), 0, 0, 1, 1), "Exceso de decimales");
        rechazar(() -> new Producto(0, "P-003", "Producto", BigDecimal.ONE, -1, 0, 1, 1), "Stock negativo");
        rechazar(() -> new Producto(0, "P-003", "Producto", BigDecimal.ONE, 0, 0, 0, 1), "ID de categoría inválido");
        System.out.println("11 comprobaciones de dominio correctas.");
    }

    private static void comprobar(boolean condicion, String nombre) {
        if (!condicion) {
            throw new AssertionError(nombre);
        }
        System.out.println("OK: " + nombre);
    }

    private static void rechazar(Runnable accion, String nombre) {
        try {
            accion.run();
            throw new AssertionError("No se rechazó: " + nombre);
        } catch (IllegalArgumentException error) {
            System.out.println("OK: " + nombre);
        }
    }
}
