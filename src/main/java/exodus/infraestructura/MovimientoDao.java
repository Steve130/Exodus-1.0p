package exodus.infraestructura;

import exodus.dominio.Movimiento;
import exodus.dominio.MovimientoRegistrado;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MovimientoDao {
    public long buscarUsuarioDemostracion(Connection conexion) throws SQLException {
        String sql = "SELECT id_usuario FROM Usuario WHERE correo = ? AND activo = TRUE";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, "movimientos@exodus.example.invalid");
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    return resultado.getLong(1);
                }
                throw new IllegalStateException("Falta el usuario de demostración. Ejecute el script de movimientos.");
            }
        }
    }

    public void insertar(Connection conexion, Movimiento movimiento, long idUsuario, long idProveedor)
            throws SQLException {
        String sql = "INSERT INTO MovimientoInventario (tipo, cantidad, id_producto, id_usuario, "
                + "motivo, id_proveedor, fecha) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, movimiento.obtenerTipo());
            sentencia.setInt(2, movimiento.obtenerCantidad());
            sentencia.setLong(3, movimiento.obtenerIdProducto());
            sentencia.setLong(4, idUsuario);
            sentencia.setString(5, movimiento.obtenerMotivo());
            if ("ENTRADA".equals(movimiento.obtenerTipo())) {
                sentencia.setLong(6, idProveedor);
            } else {
                sentencia.setNull(6, Types.BIGINT);
            }
            var fecha = movimiento.obtenerFecha();
            sentencia.setTimestamp(7, java.sql.Timestamp.valueOf(fecha == null
                    ? java.time.LocalDateTime.now() : fecha.atTime(java.time.LocalTime.now())));
            sentencia.executeUpdate();
        }
    }

    public List<MovimientoRegistrado> listar(Connection conexion) throws SQLException {
        return listar(conexion, new exodus.dominio.RangoFechas(null, null), true);
    }

    public List<MovimientoRegistrado> listar(Connection conexion, exodus.dominio.RangoFechas rango,
            boolean limitar) throws SQLException {
        String sql = "SELECT m.id_movimiento, p.codigo, p.nombre AS producto, m.tipo, m.cantidad, "
                + "m.fecha, u.nombre AS usuario, m.motivo, pr.nombre AS proveedor "
                + "FROM MovimientoInventario m JOIN Producto p ON m.id_producto = p.id_producto "
                + "JOIN Usuario u ON m.id_usuario = u.id_usuario "
                + "LEFT JOIN Proveedor pr ON m.id_proveedor = pr.id_proveedor "
                + "WHERE 1 = 1" + (rango.desde() == null ? "" : " AND DATE(m.fecha) >= ?")
                + (rango.hasta() == null ? "" : " AND DATE(m.fecha) <= ?")
                + " ORDER BY m.fecha DESC, m.id_movimiento DESC" + (limitar ? " LIMIT 100" : "");
        List<MovimientoRegistrado> movimientos = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            int indice = 1;
            if (rango.desde() != null) sentencia.setObject(indice++, rango.desde());
            if (rango.hasta() != null) sentencia.setObject(indice, rango.hasta());
            try (ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                movimientos.add(new MovimientoRegistrado(resultado.getLong("id_movimiento"),
                        resultado.getString("codigo"), resultado.getString("producto"),
                        resultado.getString("tipo"), resultado.getInt("cantidad"),
                        resultado.getTimestamp("fecha").toLocalDateTime(), resultado.getString("usuario"),
                        resultado.getString("motivo"), resultado.getString("proveedor")));
            }
        }
        }
        return movimientos;
    }
}
