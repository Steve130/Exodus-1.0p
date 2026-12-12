package exodus;

import exodus.dominio.Movimiento;

public class PruebaMovimiento {
    public static void main(String[] args) {
        comprobar(new Movimiento(1, "ENTRADA", 5, "").calcularStock(4) == 9, "Entrada de mercancía");
        comprobar(new Movimiento(1, "SALIDA", 3, "Venta").calcularStock(9) == 6, "Salida de mercancía");
        comprobar(new Movimiento(1, "SALIDA", 6, "Ajuste").calcularStock(6) == 0, "Salida de todas las existencias");
        rechazar(() -> new Movimiento(1, "SALIDA", 7, "Venta").calcularStock(6), "Salida superior al stock");
        rechazar(() -> new Movimiento(1, "ENTRADA", 0, ""), "Cantidad cero");
        rechazar(() -> new Movimiento(1, "ENTRADA", -1, ""), "Cantidad negativa");
        rechazar(() -> new Movimiento(1, "SALIDA", 1, ""), "Salida sin motivo");
        rechazar(() -> new Movimiento(1, "SALIDA", 1, "Otro"), "Motivo no válido");
        rechazar(() -> new Movimiento(1, "OTRO", 1, ""), "Tipo no válido");
        rechazar(() -> new Movimiento(0, "ENTRADA", 1, ""), "Producto no válido");
        rechazar(() -> new Movimiento(1, "ENTRADA", 1, "").calcularStock(Integer.MAX_VALUE), "Límite de existencias");
        System.out.println("11 comprobaciones de movimientos correctas.");
    }

    private static void comprobar(boolean condicion, String nombre) {
        if (!condicion) {
            throw new AssertionError(nombre);
        }
        System.out.println("OK: " + nombre);
    }

    private static void rechazar(Runnable prueba, String nombre) {
        try {
            prueba.run();
            throw new AssertionError(nombre);
        } catch (IllegalArgumentException error) {
            System.out.println("OK: " + nombre);
        }
    }
}
