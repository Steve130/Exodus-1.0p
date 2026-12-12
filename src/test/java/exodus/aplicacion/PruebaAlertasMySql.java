package exodus.aplicacion;

import exodus.dominio.Movimiento;
import exodus.dominio.Producto;
import exodus.infraestructura.AlertaDao;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.MovimientoDao;
import exodus.infraestructura.ProductoDao;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

public class PruebaAlertasMySql {
    public static void main(String[] args) throws SQLException {
        String usuario = System.getenv("EXODUS_DB_USER");
        String clave = System.getenv("EXODUS_DB_PASSWORD");
        if (usuario == null || clave == null) {
            throw new IllegalStateException("Configure las variables de conexión antes de ejecutar.");
        }
        String url = System.getenv().getOrDefault("EXODUS_DB_URL", "jdbc:mysql://localhost:3306/exodus_1_0");
        ConexionMySql fabrica = new ConexionMySql(url, usuario, clave);
        ServicioProductos servicioProductos = new ServicioProductos(fabrica);
        ServicioMovimientos movimientos = new ServicioMovimientos(fabrica);
        ProductoDao productos = new ProductoDao();
        AlertaDao alertas = new AlertaDao();
        String sufijo = UUID.randomUUID().toString().substring(0, 12);
        try (Connection base = fabrica.abrir()) {
            base.setAutoCommit(false);
            try {
                long usuarioDemo = new MovimientoDao().buscarUsuarioDemostracion(base);
                long categoria = crearCatalogo(base, "INSERT INTO Categoria (nombre) VALUES (?)", "Prueba " + sufijo);
                long proveedor = crearCatalogo(base, "INSERT INTO Proveedor (nombre) VALUES (?)", "Prueba " + sufijo);
                String codigo = "ALE-" + sufijo;
                long id = servicioProductos.registrarEnTransaccion(base, new Producto(0, codigo, "Producto de prueba",
                        BigDecimal.ONE, 6, 5, categoria, proveedor));
                comprobar(alertas.buscarActivas(base, id).isEmpty(), "Registro por encima del mínimo sin alerta");
                movimientos.registrarEnTransaccion(base, new Movimiento(id, "SALIDA", 1, "Venta"), usuarioDemo);
                List<Long> activas = alertas.buscarActivas(base, id);
                comprobar(activas.size() == 1 && stock(base, productos, id) == 5, "Alerta al llegar al mínimo");
                long primera = activas.getFirst();
                comprobar(alertas.listar(base, "ACTIVA").stream().anyMatch(a -> a.idAlerta() == primera
                        && a.stockActual() == 5 && a.stockMinimo() == 5), "Consulta de alerta activa");
                movimientos.registrarEnTransaccion(base, new Movimiento(id, "SALIDA", 1, "Venta"), usuarioDemo);
                comprobar(alertas.buscarActivas(base, id).equals(List.of(primera)), "Sin alertas duplicadas");
                movimientos.registrarEnTransaccion(base, new Movimiento(id, "ENTRADA", 2, ""), usuarioDemo);
                comprobar(alertas.buscarActivas(base, id).isEmpty() && alertas.listar(base, "CERRADA").stream()
                        .anyMatch(a -> a.idAlerta() == primera), "Alerta cerrada al superar el mínimo");
                var punto = base.setSavepoint();
                movimientos.registrarEnTransaccion(base, new Movimiento(id, "SALIDA", 1, "Venta"), usuarioDemo);
                comprobar(alertas.buscarActivas(base, id).size() == 1
                        && !alertas.buscarActivas(base, id).contains(primera), "Nueva alerta en otro ciclo de bajo stock");
                base.rollback(punto);
                comprobar(stock(base, productos, id) == 6 && alertas.buscarActivas(base, id).isEmpty(),
                        "Reversión de existencias y alerta");
                servicioProductos.actualizarEnTransaccion(base, new Producto(id, codigo, "Producto de prueba",
                        BigDecimal.ONE, 0, 6, categoria, proveedor));
                comprobar(stock(base, productos, id) == 6 && alertas.buscarActivas(base, id).size() == 1,
                        "Alerta al cambiar el mínimo sin cambiar el stock");
                servicioProductos.actualizarEnTransaccion(base, new Producto(id, codigo, "Producto de prueba",
                        BigDecimal.ONE, 0, 5, categoria, proveedor));
                comprobar(alertas.buscarActivas(base, id).isEmpty(), "Cierre al reducir el mínimo");
                long nuevo = servicioProductos.registrarEnTransaccion(base, new Producto(0, "BAJO-" + sufijo,
                        "Producto de prueba", BigDecimal.ONE, 0, 0, categoria, proveedor));
                comprobar(alertas.buscarActivas(base, nuevo).size() == 1, "Alerta inicial con stock cero y mínimo cero");
                System.out.println("10 comprobaciones de alertas correctas.");
            } finally {
                // Se revierten los cambios para conservar los datos de la base de prueba.
                base.rollback();
                System.out.println("Transacción de prueba revertida.");
            }
        }
    }

    private static int stock(Connection base, ProductoDao productos, long id) throws SQLException {
        return productos.buscarPorId(base, id).orElseThrow().obtenerStockActual();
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
