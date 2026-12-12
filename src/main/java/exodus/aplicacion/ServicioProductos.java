package exodus.aplicacion;

import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.CatalogoDao;
import exodus.infraestructura.ProductoDao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ServicioProductos {
    private final ConexionMySql conexion;
    private final ProductoDao productos = new ProductoDao();
    private final CatalogoDao catalogos = new CatalogoDao();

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
        try (Connection base = conexion.abrir()) {
            return catalogos.listarCategorias(base);
        }
    }

    public List<String> listarProveedores() throws SQLException {
        try (Connection base = conexion.abrir()) {
            return catalogos.listarProveedores(base);
        }
    }
}
