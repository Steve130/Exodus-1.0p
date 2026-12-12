package exodus.aplicacion;

import exodus.dominio.Movimiento;
import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.MovimientoDao;
import exodus.infraestructura.ProductoDao;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public class PruebaMovimientosMySql {
    public static void main(String[] args) throws SQLException {
        String usuario = System.getenv("EXODUS_DB_USER");
        String clave = System.getenv("EXODUS_DB_PASSWORD");
        if (usuario == null || clave == null) {
            throw new IllegalStateException("Configure las variables de conexión antes de ejecutar.");
        }
        String url = System.getenv().getOrDefault("EXODUS_DB_URL", "jdbc:mysql://localhost:3306/exodus_1_0");
        ConexionMySql fabrica = new ConexionMySql(url, usuario, clave);
        ServicioMovimientos servicio = new ServicioMovimientos(fabrica);
        ProductoDao productos = new ProductoDao();
        MovimientoDao movimientos = new MovimientoDao();
        String sufijo = UUID.randomUUID().toString().substring(0, 12);
        try (Connection base = fabrica.abrir()) {
            base.setAutoCommit(false);
            try {
                long idUsuario = movimientos.buscarUsuarioDemostracion(base);
                long categoria = crearCatalogo(base, "INSERT INTO Categoria (nombre) VALUES (?)", "Prueba " + sufijo);
                long proveedor = crearCatalogo(base, "INSERT INTO Proveedor (nombre) VALUES (?)", "Prueba " + sufijo);
                long id = productos.insertar(base, new Producto(0, "MOV-" + sufijo, "Producto de prueba",
                        new BigDecimal("1000.00"), 4, 2, categoria, proveedor));
                servicio.registrarEnTransaccion(base, new Movimiento(id, "ENTRADA", 5, ""), idUsuario);
                comprobar(stock(base, productos, id) == 9, "Entrada: 4 + 5 = 9");
                comprobar(movimientos.listar(base).stream().anyMatch(m -> m.codigo().equals("MOV-" + sufijo)
                        && m.tipo().equals("ENTRADA") && m.cantidad() == 5 && m.proveedor().equals("Prueba " + sufijo)),
                        "Historial de entrada y proveedor registrado");
                servicio.registrarEnTransaccion(base, new Movimiento(id, "SALIDA", 3, "Venta"), idUsuario);
                comprobar(stock(base, productos, id) == 6, "Salida: 9 - 3 = 6");
                comprobar(movimientos.listar(base).stream().anyMatch(m -> m.codigo().equals("MOV-" + sufijo)
                        && m.tipo().equals("SALIDA") && m.cantidad() == 3 && "Venta".equals(m.motivo())),
                        "Historial de salida y motivo registrado");
                try {
                    servicio.registrarEnTransaccion(base, new Movimiento(id, "SALIDA", 7, "Venta"), idUsuario);
                    throw new AssertionError("Se permitió una salida sin existencias suficientes.");
                } catch (IllegalArgumentException error) {
                    comprobar(stock(base, productos, id) == 6 && contar(base, id) == 2,
                            "Salida rechazada sin alterar el stock ni el historial");
                }
                // Se provoca un error de clave foránea para comprobar la reversión del cambio de stock.
                var punto = base.setSavepoint();
                try {
                    servicio.registrarEnTransaccion(base, new Movimiento(id, "ENTRADA", 2, ""), -1);
                    throw new AssertionError("Se permitió registrar un usuario inexistente.");
                } catch (SQLException error) {
                    if (error.getErrorCode() != 1452) {
                        throw error;
                    }
                    base.rollback(punto);
                    comprobar(stock(base, productos, id) == 6 && contar(base, id) == 2,
                            "Reversión de existencias e historial después del error");
                }
                System.out.println("Prueba de movimientos finalizada correctamente.");
            } finally {
                base.rollback();
                System.out.println("Transacción de prueba revertida.");
            }
        }
    }

    private static int stock(Connection base, ProductoDao productos, long id) throws SQLException {
        return productos.buscarPorId(base, id).orElseThrow().obtenerStockActual();
    }

    private static int contar(Connection base, long id) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement(
                "SELECT COUNT(*) FROM MovimientoInventario WHERE id_producto = ?")) {
            sentencia.setLong(1, id);
            try (ResultSet resultado = sentencia.executeQuery()) {
                resultado.next();
                return resultado.getInt(1);
            }
        }
    }

    private static long crearCatalogo(Connection base, String sql, String nombre) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, nombre);
            sentencia.executeUpdate();
            try (ResultSet resultado = sentencia.getGeneratedKeys()) {
                if (resultado.next()) {
                    return resultado.getLong(1);
                }
                throw new SQLException("No se obtuvo el ID del catálogo.");
            }
        }
    }

    private static void comprobar(boolean condicion, String nombre) {
        if (!condicion) {
            throw new AssertionError(nombre);
        }
        System.out.println("OK: " + nombre);
    }
}
