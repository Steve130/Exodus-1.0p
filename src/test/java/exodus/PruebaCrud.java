package exodus;

import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.ProductoDao;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public class PruebaCrud {
    public static void main(String[] args) throws SQLException {
        String usuario = System.getenv("EXODUS_DB_USER");
        String clave = System.getenv("EXODUS_DB_PASSWORD");
        if (usuario == null || clave == null) {
            throw new IllegalStateException("Configure las variables de conexión antes de ejecutar.");
        }
        String url = System.getenv().getOrDefault("EXODUS_DB_URL", "jdbc:mysql://localhost:3306/exodus_1_0");
        ConexionMySql fabrica = new ConexionMySql(url, usuario, clave);
        ProductoDao dao = new ProductoDao();
        String sufijo = UUID.randomUUID().toString().substring(0, 12);
        try (Connection conexion = fabrica.abrir()) {
            conexion.setAutoCommit(false);
            try {
                System.out.println("OK: conexión JDBC establecida.");
                long categoria = crearCatalogo(conexion, "INSERT INTO Categoria (nombre) VALUES (?)", "Prueba " + sufijo);
                long proveedor = crearCatalogo(conexion, "INSERT INTO Proveedor (nombre) VALUES (?)", "Prueba " + sufijo);
                Producto nuevo = new Producto(0, "TEST-" + sufijo, "Cuaderno de prueba",
                        new BigDecimal("4500.00"), 4, 5, categoria, proveedor);
                long id = dao.insertar(conexion, nuevo);
                comprobar(id > 0, "INSERT: producto registrado con ID " + id);
                Producto encontrado = dao.buscarPorId(conexion, id).orElseThrow();
                comprobar(encontrado.obtenerCodigo().equals(nuevo.obtenerCodigo())
                        && encontrado.obtenerStockActual() == 4 && encontrado.tieneStockBajo(),
                        "SELECT: producto consultado e indicador de stock bajo");
                comprobar(dao.listar(conexion).stream().anyMatch(p -> p.obtenerIdProducto() == id),
                        "SELECT: producto presente en el inventario");
                // Se usa otra cantidad para comprobar que el stock no cambia al editar.
                Producto actualizado = new Producto(id, nuevo.obtenerCodigo(), "Cuaderno actualizado",
                        new BigDecimal("5000.00"), 9, 6, categoria, proveedor);
                comprobar(dao.actualizar(conexion, actualizado), "UPDATE: modificación registrada");
                Producto despues = dao.buscarPorId(conexion, id).orElseThrow();
                comprobar(despues.obtenerPrecio().equals(new BigDecimal("5000.00"))
                        && despues.obtenerNombre().equals("Cuaderno actualizado")
                        && despues.obtenerStockMinimo() == 6 && despues.obtenerStockActual() == encontrado.obtenerStockActual(),
                        "SELECT: cambios verificados y stock conservado");
                try {
                    dao.insertar(conexion, nuevo);
                    throw new AssertionError("La base permitió un código duplicado.");
                } catch (SQLException error) {
                    if (error.getErrorCode() != 1062) {
                        throw error;
                    }
                    System.out.println("OK: código duplicado rechazado.");
                }
                comprobar(dao.eliminar(conexion, id), "DELETE: producto eliminado");
                comprobar(dao.buscarPorId(conexion, id).isEmpty(), "SELECT: eliminación verificada");
                System.out.println("Prueba CRUD finalizada correctamente.");
            } finally {
                // Se revierten los cambios para no dejar los datos de prueba en la base de datos, aunque falle una comprobación.
                conexion.rollback();
                System.out.println("Transacción de prueba revertida.");
            }
        }
    }

    private static long crearCatalogo(Connection conexion, String sql, String nombre) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
