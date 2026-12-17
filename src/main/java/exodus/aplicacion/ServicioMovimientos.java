package exodus.aplicacion;

import exodus.dominio.Movimiento;
import exodus.dominio.MovimientoRegistrado;
import exodus.dominio.Producto;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.MovimientoDao;
import exodus.infraestructura.ProductoDao;
import exodus.infraestructura.UsuarioDao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ServicioMovimientos {
    private final ConexionMySql conexion;
    private final ServicioAlertas alertas;
    private final MovimientoDao movimientos = new MovimientoDao();
    private final ProductoDao productos = new ProductoDao();

    public ServicioMovimientos(ConexionMySql conexion) {
        this.conexion = conexion;
        this.alertas = new ServicioAlertas(conexion);
    }

    public List<MovimientoRegistrado> listarMovimientos() throws SQLException {
        try (Connection base = conexion.abrir()) {
            return movimientos.listar(base);
        }
    }

    public List<MovimientoRegistrado> listarMovimientos(exodus.dominio.RangoFechas rango) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return movimientos.listar(base, rango, false);
        }
    }

    public void registrar(Movimiento movimiento, long idUsuario) throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                if (!new UsuarioDao().tienePermiso(base, idUsuario, "REGISTRAR_MOVIMIENTOS")) {
                    throw new SecurityException("El usuario no tiene permiso para registrar movimientos.");
                }
                registrarEnTransaccion(base, movimiento, idUsuario);
                new exodus.infraestructura.BitacoraDao().registrar(base, "Movimiento registrado. Producto ID: "
                        + movimiento.obtenerIdProducto(), idUsuario);
                base.commit();
            } catch (SQLException | RuntimeException error) {
                // Si falla el registro, se revierte también el cambio de existencias.
                try {
                    base.rollback();
                } catch (SQLException errorReversion) {
                    error.addSuppressed(errorReversion);
                }
                throw error;
            }
        }
    }

    void registrarEnTransaccion(Connection base, Movimiento movimiento, long idUsuario) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para registrar el movimiento.");
        }
        Producto producto = productos.buscarParaMovimiento(base, movimiento.obtenerIdProducto())
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe."));
        int cantidad = movimiento.calcularStock(producto.obtenerStockActual());
        productos.actualizarStock(base, producto.obtenerIdProducto(), cantidad);
        long proveedor = movimiento.obtenerIdProveedor() == null
                ? producto.obtenerIdProveedor() : movimiento.obtenerIdProveedor();
        movimientos.insertar(base, movimiento, idUsuario, proveedor);
        alertas.actualizarEnTransaccion(base, producto.obtenerIdProducto());
    }
}
