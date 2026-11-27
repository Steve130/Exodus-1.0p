package exodus.aplicacion;

import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.ProductoDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ServicioProductos {
    private final ConexionMySql conexion;
    private final ProductoDao productos = new ProductoDao();

    public ServicioProductos(ConexionMySql conexion) {
        this.conexion = conexion;
    }

    public void verificarConexion() throws SQLException {
        try (Connection base = conexion.abrir()) {
            if (!base.isValid(5)) {
                throw new SQLException("La conexión no es válida.");
            }
        }
    }

    public long registrarProducto(Producto producto) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.insertar(base, producto);
        }
    }

    public List<Producto> listarProductos() throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.listar(base);
        }
    }

    public Optional<Producto> buscarProducto(long idProducto) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.buscarPorId(base, idProducto);
        }
    }

    public boolean actualizarProducto(Producto producto) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.actualizar(base, producto);
        }
    }

    public boolean eliminarProducto(long idProducto) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.eliminar(base, idProducto);
        }
    }

    public List<String> listarCategorias() throws SQLException {
        return listarCatalogo("SELECT id_categoria, nombre FROM Categoria ORDER BY nombre");
    }

    public List<String> listarProveedores() throws SQLException {
        return listarCatalogo("SELECT id_proveedor, nombre FROM Proveedor ORDER BY nombre");
    }

    private List<String> listarCatalogo(String sql) throws SQLException {
        List<String> registros = new ArrayList<>();
        try (Connection base = conexion.abrir();
             PreparedStatement sentencia = base.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                registros.add(resultado.getLong(1) + " - " + resultado.getString(2));
            }
        }
        return registros;
    }
}
