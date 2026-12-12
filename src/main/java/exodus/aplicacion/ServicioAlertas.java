package exodus.aplicacion;

import exodus.dominio.AlertaRegistrada;
import exodus.dominio.Producto;
import exodus.infraestructura.AlertaDao;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.ProductoDao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ServicioAlertas {
    private final ConexionMySql conexion;
    private final AlertaDao alertas = new AlertaDao();
    private final ProductoDao productos = new ProductoDao();

    public ServicioAlertas(ConexionMySql conexion) {
        this.conexion = conexion;
    }

    public List<AlertaRegistrada> listar(String estado) throws SQLException {
        if (!"ACTIVA".equals(estado) && !"CERRADA".equals(estado)) {
            throw new IllegalArgumentException("Estado de alerta no válido.");
        }
        try (Connection base = conexion.abrir()) {
            return alertas.listar(base, estado);
        }
    }

    void actualizarEnTransaccion(Connection base, long idProducto) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para actualizar las alertas.");
        }
        // Se bloquea el producto para que dos operaciones no generen la misma alerta.
        Producto producto = productos.buscarParaMovimiento(base, idProducto)
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe."));
        List<Long> activas = alertas.buscarActivas(base, idProducto);
        if (producto.tieneStockBajo()) {
            if (activas.isEmpty()) {
                alertas.insertar(base, idProducto);
            } else {
                // Se conserva la primera alerta si ya existen varias activas.
                for (int i = 1; i < activas.size(); i++) {
                    alertas.cerrar(base, activas.get(i));
                }
            }
        } else {
            for (long idAlerta : activas) {
                alertas.cerrar(base, idAlerta);
            }
        }
    }

    public void actualizarExistentes() throws SQLException {
        List<Producto> existentes;
        try (Connection base = conexion.abrir()) {
            existentes = productos.listar(base);
        }
        for (Producto producto : existentes) {
            try (Connection base = conexion.abrir()) {
                base.setAutoCommit(false);
                try {
                    if (productos.buscarParaMovimiento(base, producto.obtenerIdProducto()).isPresent()) {
                        actualizarEnTransaccion(base, producto.obtenerIdProducto());
                    }
                    base.commit();
                } catch (SQLException | RuntimeException error) {
                    try {
                        base.rollback();
                    } catch (SQLException errorReversion) {
                        error.addSuppressed(errorReversion);
                    }
                    throw error;
                }
            }
        }
    }
}
