package exodus.aplicacion;

import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.BitacoraDao;
import exodus.infraestructura.CatalogoDao;
import exodus.infraestructura.ProductoDao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ServicioProductos {
    private final ConexionMySql conexion;
    private final ServicioAlertas alertas;
    private final ProductoDao productos = new ProductoDao();
    private final CatalogoDao catalogos = new CatalogoDao();

    public ServicioProductos(ConexionMySql conexion) {
        this.conexion = conexion;
        this.alertas = new ServicioAlertas(conexion);
    }

    public void verificarConexion() throws SQLException {
        try (Connection base = conexion.abrir()) {
            if (!base.isValid(5)) {
                throw new SQLException("La conexión no es válida.");
            }
        }
    }

    public long registrarProducto(Producto producto) throws SQLException {
        return registrarProducto(producto, 0);
    }

    public long registrarProducto(Producto producto, long idUsuario) throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                long idProducto = registrarEnTransaccion(base, producto);
                if (idUsuario > 0) new BitacoraDao().registrar(base, "Producto registrado. ID: " + idProducto, idUsuario);
                base.commit();
                return idProducto;
            } catch (SQLException | RuntimeException error) {
                revertir(base, error);
                throw error;
            }
        }
    }

    public List<Producto> listarProductos() throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.listar(base);
        }
    }

    public List<Producto> listarProductos(exodus.dominio.RangoFechas rango) throws SQLException {
        if (!rango.activo()) return listarProductos();
        try (Connection base = conexion.abrir()) {
            var ids = productos.productosConMovimientos(base, rango);
            return productos.listar(base).stream()
                    .filter(p -> ids.contains(p.obtenerIdProducto())).toList();
        }
    }

    public Optional<Producto> buscarProducto(long idProducto) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.buscarPorId(base, idProducto);
        }
    }

    public boolean actualizarProducto(Producto producto) throws SQLException {
        return actualizarProducto(producto, 0);
    }

    public boolean actualizarProducto(Producto producto, long idUsuario) throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                boolean actualizado = actualizarEnTransaccion(base, producto);
                if (actualizado && idUsuario > 0) new BitacoraDao().registrar(base, "Producto actualizado. ID: " + producto.obtenerIdProducto(), idUsuario);
                base.commit();
                return actualizado;
            } catch (SQLException | RuntimeException error) {
                revertir(base, error);
                throw error;
            }
        }
    }

    public boolean eliminarProducto(long idProducto) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return productos.eliminar(base, idProducto);
        }
    }

    public boolean eliminarProducto(long idProducto, long idUsuario) throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                boolean eliminado = productos.eliminar(base, idProducto);
                if (eliminado) new BitacoraDao().registrar(base, "Producto eliminado. ID: " + idProducto, idUsuario);
                base.commit();
                return eliminado;
            } catch (SQLException | RuntimeException error) {
                revertir(base, error);
                throw error;
            }
        }
    }

    long registrarEnTransaccion(Connection base, Producto producto) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para registrar el producto.");
        }
        long idProducto = productos.insertar(base, producto);
        alertas.actualizarEnTransaccion(base, idProducto);
        return idProducto;
    }

    boolean actualizarEnTransaccion(Connection base, Producto producto) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para actualizar el producto.");
        }
        if (!productos.actualizar(base, producto)) {
            return false;
        }
        alertas.actualizarEnTransaccion(base, producto.obtenerIdProducto());
        return true;
    }

    private void revertir(Connection base, Exception error) {
        try {
            base.rollback();
        } catch (SQLException errorReversion) {
            error.addSuppressed(errorReversion);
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
