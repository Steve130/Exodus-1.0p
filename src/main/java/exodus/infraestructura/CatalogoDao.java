package exodus.infraestructura;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CatalogoDao {
    public List<String> listarCategorias(Connection conexion) throws SQLException {
        return listar(conexion, "SELECT id_categoria, nombre FROM Categoria ORDER BY nombre");
    }

    public List<String> listarProveedores(Connection conexion) throws SQLException {
        return listar(conexion, "SELECT id_proveedor, nombre FROM Proveedor ORDER BY nombre");
    }

    private List<String> listar(Connection conexion, String sql) throws SQLException {
        List<String> registros = new ArrayList<>();
        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                registros.add(resultado.getLong(1) + " - " + resultado.getString(2));
            }
        }
        return registros;
    }
}
