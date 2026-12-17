package exodus.infraestructura;

import exodus.dominio.Producto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductoDao {
    private static final String CAMPOS = "id_producto, codigo, nombre, precio, stock_actual, "
            + "stock_minimo, id_categoria, id_proveedor";

    public java.util.Set<Long> productosConMovimientos(Connection conexion,
            exodus.dominio.RangoFechas rango) throws SQLException {
        var ids = new java.util.HashSet<Long>();
        String sql = "SELECT DISTINCT id_producto FROM MovimientoInventario WHERE 1 = 1"
                + (rango.desde() == null ? "" : " AND DATE(fecha) >= ?")
                + (rango.hasta() == null ? "" : " AND DATE(fecha) <= ?");
        try (var sentencia = conexion.prepareStatement(sql)) {
            int indice = 1;
            if (rango.desde() != null) sentencia.setObject(indice++, rango.desde());
            if (rango.hasta() != null) sentencia.setObject(indice, rango.hasta());
            try (var resultado = sentencia.executeQuery()) {
                while (resultado.next()) ids.add(resultado.getLong(1));
            }
        }
        return ids;
    }

    public long insertar(Connection conexion, Producto producto) throws SQLException {
        String sql = "INSERT INTO Producto (codigo, nombre, precio, stock_actual, stock_minimo, "
                + "id_categoria, id_proveedor) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, producto.obtenerCodigo());
            sentencia.setString(2, producto.obtenerNombre());
            sentencia.setBigDecimal(3, producto.obtenerPrecio());
            sentencia.setInt(4, producto.obtenerStockActual());
            sentencia.setInt(5, producto.obtenerStockMinimo());
            sentencia.setLong(6, producto.obtenerIdCategoria());
            sentencia.setLong(7, producto.obtenerIdProveedor());
            sentencia.executeUpdate();
            try (ResultSet resultado = sentencia.getGeneratedKeys()) {
                if (resultado.next()) {
                    return resultado.getLong(1);
                }
                throw new SQLException("No se obtuvo el identificador del producto.");
            }
        }
    }

    public List<Producto> listar(Connection conexion) throws SQLException {
        String sql = "SELECT " + CAMPOS + " FROM Producto ORDER BY codigo";
        List<Producto> productos = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                productos.add(leerProducto(resultado));
            }
        }
        return productos;
    }

    public Optional<Producto> buscarPorId(Connection conexion, long idProducto) throws SQLException {
        String sql = "SELECT " + CAMPOS + " FROM Producto WHERE id_producto = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, idProducto);
            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next() ? Optional.of(leerProducto(resultado)) : Optional.empty();
            }
        }
    }

    public Optional<Producto> buscarParaMovimiento(Connection conexion, long idProducto) throws SQLException {
        // Se bloquea el producto mientras se actualizan sus existencias.
        String sql = "SELECT " + CAMPOS + " FROM Producto WHERE id_producto = ? FOR UPDATE";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, idProducto);
            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next() ? Optional.of(leerProducto(resultado)) : Optional.empty();
            }
        }
    }

    public void actualizarStock(Connection conexion, long idProducto, int cantidad) throws SQLException {
        String sql = "UPDATE Producto SET stock_actual = ? WHERE id_producto = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, cantidad);
            sentencia.setLong(2, idProducto);
            if (sentencia.executeUpdate() != 1) {
                throw new SQLException("No se pudieron actualizar las existencias.");
            }
        }
    }

    public boolean actualizar(Connection conexion, Producto producto) throws SQLException {
        // No se modifica el stock actual, ya que las entradas y salidas se manejan desde Movimientos.
        String sql = "UPDATE Producto SET codigo = ?, nombre = ?, precio = ?, stock_minimo = ?, "
                + "id_categoria = ?, id_proveedor = ? WHERE id_producto = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, producto.obtenerCodigo());
            sentencia.setString(2, producto.obtenerNombre());
            sentencia.setBigDecimal(3, producto.obtenerPrecio());
            sentencia.setInt(4, producto.obtenerStockMinimo());
            sentencia.setLong(5, producto.obtenerIdCategoria());
            sentencia.setLong(6, producto.obtenerIdProveedor());
            sentencia.setLong(7, producto.obtenerIdProducto());
            return sentencia.executeUpdate() > 0;
        }
    }

    public boolean eliminar(Connection conexion, long idProducto) throws SQLException {
        // No se pueden eliminar productos que tengan movimientos o alertas asociados.
        String sql = "DELETE FROM Producto WHERE id_producto = ?";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, idProducto);
            return sentencia.executeUpdate() > 0;
        }
    }

    private Producto leerProducto(ResultSet resultado) throws SQLException {
        return new Producto(resultado.getLong("id_producto"), resultado.getString("codigo"),
                resultado.getString("nombre"), resultado.getBigDecimal("precio"),
                resultado.getInt("stock_actual"), resultado.getInt("stock_minimo"),
                resultado.getLong("id_categoria"), resultado.getLong("id_proveedor"));
    }
}
