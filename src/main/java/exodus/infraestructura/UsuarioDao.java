package exodus.infraestructura;

import exodus.dominio.UsuarioSesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioDao {
    public record Cuenta(UsuarioSesion usuario, String hash, boolean activa, int intentos,
            boolean bloqueada, boolean teniaBloqueo, long idRol) {
        @Override
        public String toString() {
            return "Cuenta " + usuario.id();
        }
    }

    public Optional<Cuenta> buscarParaAcceso(Connection base, String correo) throws SQLException {
        return buscarCuenta(base, correo, true);
    }

    public Optional<Cuenta> buscarParaSesion(Connection base, String correo) throws SQLException {
        return buscarCuenta(base, correo, false);
    }

    private Optional<Cuenta> buscarCuenta(Connection base, String correo, boolean bloquear) throws SQLException {
        String sql = "SELECT u.id_usuario, u.nombre, u.correo, u.clave_hash, u.activo, u.id_rol, "
                + "u.version_acceso, u.intentos_fallidos, u.bloqueado_hasta IS NOT NULL AS tenia_bloqueo, "
                + "COALESCE(u.bloqueado_hasta > CURRENT_TIMESTAMP, FALSE) AS bloqueada, r.nombre AS rol "
                + "FROM Usuario u JOIN Rol r ON u.id_rol = r.id_rol WHERE u.correo = ?"
                + (bloquear ? " FOR UPDATE" : "");
        try (PreparedStatement sentencia = base.prepareStatement(sql)) {
            sentencia.setString(1, correo);
            try (ResultSet fila = sentencia.executeQuery()) {
                if (!fila.next()) {
                    return Optional.empty();
                }
                UsuarioSesion usuario = new UsuarioSesion(fila.getLong("id_usuario"),
                        fila.getString("nombre"), fila.getString("correo"), fila.getString("rol"), fila.getLong("version_acceso"));
                return Optional.of(new Cuenta(usuario, fila.getString("clave_hash"), fila.getBoolean("activo"),
                        fila.getInt("intentos_fallidos"), fila.getBoolean("bloqueada"),
                        fila.getBoolean("tenia_bloqueo"), fila.getLong("id_rol")));
            }
        }
    }

    public List<String> listarPermisos(Connection base, long idRol) throws SQLException {
        String sql = "SELECT p.nombre FROM RolPermiso rp JOIN Permiso p ON rp.id_permiso = p.id_permiso "
                + "WHERE rp.id_rol = ? ORDER BY p.nombre";
        List<String> permisos = new ArrayList<>();
        try (PreparedStatement sentencia = base.prepareStatement(sql)) {
            sentencia.setLong(1, idRol);
            try (ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    permisos.add(filas.getString(1));
                }
            }
        }
        return permisos;
    }

    public void registrarFallos(Connection base, long id, int intentos, boolean bloquear) throws SQLException {
        String sql = "UPDATE Usuario SET intentos_fallidos = ?, bloqueado_hasta = "
                + "CASE WHEN ? THEN DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 15 MINUTE) ELSE NULL END "
                + "WHERE id_usuario = ?";
        try (PreparedStatement sentencia = base.prepareStatement(sql)) {
            sentencia.setInt(1, intentos);
            sentencia.setBoolean(2, bloquear);
            sentencia.setLong(3, id);
            sentencia.executeUpdate();
        }
    }

    public boolean tienePermiso(Connection base, long id, String permiso) throws SQLException {
        String sql = "SELECT u.id_usuario FROM Usuario u JOIN RolPermiso rp ON u.id_rol = rp.id_rol "
                + "JOIN Permiso p ON rp.id_permiso = p.id_permiso "
                + "WHERE u.id_usuario = ? AND u.activo = TRUE AND p.nombre = ? FOR SHARE";
        try (PreparedStatement sentencia = base.prepareStatement(sql)) {
            sentencia.setLong(1, id);
            sentencia.setString(2, permiso);
            try (ResultSet fila = sentencia.executeQuery()) {
                return fila.next();
            }
        }
    }

    public boolean crearAdministradorInicial(Connection base, String nombre, String correo, String hash)
            throws SQLException {
        long idRol;
        // Se bloquea el rol para evitar que se creen dos administradores iniciales al mismo tiempo.
        try (PreparedStatement sentencia = base.prepareStatement(
                "SELECT id_rol FROM Rol WHERE nombre = ? FOR UPDATE")) {
            sentencia.setString(1, "Administrador del sistema");
            try (ResultSet fila = sentencia.executeQuery()) {
                if (!fila.next()) {
                    throw new IllegalStateException("Ejecute primero el script de roles y permisos.");
                }
                idRol = fila.getLong(1);
            }
        }
        try (PreparedStatement sentencia = base.prepareStatement(
                "SELECT id_usuario FROM Usuario WHERE id_rol = ? LIMIT 1 FOR UPDATE")) {
            sentencia.setLong(1, idRol);
            try (ResultSet fila = sentencia.executeQuery()) {
                if (fila.next()) {
                    return false;
                }
            }
        }
        try (PreparedStatement sentencia = base.prepareStatement(
                "INSERT INTO Usuario (nombre, correo, clave_hash, activo, id_rol) VALUES (?, ?, ?, TRUE, ?)")) {
            sentencia.setString(1, nombre);
            sentencia.setString(2, correo);
            sentencia.setString(3, hash);
            sentencia.setLong(4, idRol);
            sentencia.executeUpdate();
        }
        return true;
    }
}
