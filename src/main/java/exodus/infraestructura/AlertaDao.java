package exodus.infraestructura;

import exodus.dominio.AlertaRegistrada;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AlertaDao {
    public List<Long> buscarActivas(Connection conexion, long idProducto) throws SQLException {
        String sql = "SELECT id_alerta FROM AlertaStock WHERE id_producto = ? AND estado = 'ACTIVA' "
                + "ORDER BY id_alerta FOR UPDATE";
        List<Long> alertas = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, idProducto);
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    alertas.add(resultado.getLong("id_alerta"));
                }
            }
        }
        return alertas;
    }

    public void insertar(Connection conexion, long idProducto) throws SQLException {
        String sql = "INSERT INTO AlertaStock (id_producto) VALUES (?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, idProducto);
            sentencia.executeUpdate();
        }
    }

    public void cerrar(Connection conexion, long idAlerta) throws SQLException {
        String sql = "UPDATE AlertaStock SET estado = 'CERRADA' WHERE id_alerta = ? AND estado = 'ACTIVA'";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setLong(1, idAlerta);
            sentencia.executeUpdate();
        }
    }

    public List<AlertaRegistrada> listar(Connection conexion, String estado) throws SQLException {
        String sql = "SELECT a.id_alerta, p.id_producto, p.codigo, p.nombre, p.stock_actual, "
                + "p.stock_minimo, a.fecha, a.estado FROM AlertaStock a "
                + "JOIN Producto p ON a.id_producto = p.id_producto WHERE a.estado = ? "
                + "ORDER BY a.fecha DESC, a.id_alerta DESC";
        List<AlertaRegistrada> alertas = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, estado);
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    alertas.add(new AlertaRegistrada(resultado.getLong("id_alerta"),
                            resultado.getLong("id_producto"), resultado.getString("codigo"),
                            resultado.getString("nombre"), resultado.getInt("stock_actual"),
                            resultado.getInt("stock_minimo"), resultado.getTimestamp("fecha").toLocalDateTime(),
                            resultado.getString("estado")));
                }
            }
        }
        return alertas;
    }
}
