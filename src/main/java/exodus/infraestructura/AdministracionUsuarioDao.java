package exodus.infraestructura;

import exodus.dominio.Rol;
import exodus.dominio.Usuario;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AdministracionUsuarioDao {
    public static final String CORREO_DEMO = "movimientos@exodus.example.invalid";
    private static final String ADMINISTRADOR = "Administrador del sistema";
    private static final String CONSULTA = "SELECT u.id_usuario, u.nombre, u.correo, u.id_rol, u.activo, "
            + "r.nombre AS rol FROM Usuario u JOIN Rol r ON u.id_rol = r.id_rol";

    private Usuario leer(ResultSet fila) throws SQLException {
        String correo = fila.getString("correo");
        String rol = fila.getString("rol");
        return new Usuario(fila.getLong("id_usuario"), fila.getString("nombre"), correo,
                fila.getLong("id_rol"), rol, fila.getBoolean("activo"),
                CORREO_DEMO.equalsIgnoreCase(correo) || "Demostración local".equals(rol));
    }

    public List<Usuario> listar(Connection base) throws SQLException {
        List<Usuario> usuarios = new ArrayList<>();
        try (PreparedStatement sentencia = base.prepareStatement(CONSULTA + " ORDER BY u.nombre, u.id_usuario");
                ResultSet filas = sentencia.executeQuery()) {
            while (filas.next()) {
                usuarios.add(leer(filas));
            }
        }
        return usuarios;
    }

    public Optional<Usuario> buscar(Connection base, long id, boolean bloquear) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement(CONSULTA + " WHERE u.id_usuario = ?"
                + (bloquear ? " FOR UPDATE" : ""))) {
            sentencia.setLong(1, id);
            try (ResultSet fila = sentencia.executeQuery()) {
                return fila.next() ? Optional.of(leer(fila)) : Optional.empty();
            }
        }
    }

    public List<Rol> listarRoles(Connection base) throws SQLException {
        List<Rol> roles = new ArrayList<>();
        UsuarioDao dao = new UsuarioDao();
        try (PreparedStatement sentencia = base.prepareStatement("SELECT id_rol, nombre FROM Rol ORDER BY nombre");
                ResultSet filas = sentencia.executeQuery()) {
            while (filas.next()) {
                long id = filas.getLong(1);
                List<String> permisos = dao.listarPermisos(base, id);
                if (!permisos.isEmpty()) {
                    roles.add(new Rol(id, filas.getString(2), List.copyOf(permisos)));
                }
            }
        }
        return roles;
    }

    public long bloquearRolAdministrador(Connection base) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement("SELECT id_rol FROM Rol WHERE nombre = ? FOR UPDATE")) {
            sentencia.setString(1, ADMINISTRADOR);
            try (ResultSet fila = sentencia.executeQuery()) {
                if (!fila.next()) {
                    throw new SQLException("No existe el rol de administrador.");
                }
                return fila.getLong(1);
            }
        }
    }

    public boolean existeOtroAdministrador(Connection base, long rol, long id) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement(
                "SELECT id_usuario FROM Usuario WHERE id_rol = ? AND activo = TRUE AND id_usuario <> ? LIMIT 1 FOR UPDATE")) {
            sentencia.setLong(1, rol);
            sentencia.setLong(2, id);
            try (ResultSet fila = sentencia.executeQuery()) {
                return fila.next();
            }
        }
    }

    public long registrar(Connection base, String nombre, String correo, String hash, long rol) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement(
                "INSERT INTO Usuario (nombre, correo, clave_hash, id_rol, activo) VALUES (?, ?, ?, ?, TRUE)",
                Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, nombre);
            sentencia.setString(2, correo);
            sentencia.setString(3, hash);
            sentencia.setLong(4, rol);
            sentencia.executeUpdate();
            try (ResultSet fila = sentencia.getGeneratedKeys()) {
                if (!fila.next()) {
                    throw new SQLException("No se obtuvo el identificador del usuario.");
                }
                return fila.getLong(1);
            }
        }
    }

    public void actualizar(Connection base, long id, String nombre, String correo, long rol, String hash)
            throws SQLException {
        String sql = "UPDATE Usuario SET nombre = ?, correo = ?, id_rol = ?, version_acceso = version_acceso + 1";
        if (hash != null) {
            sql += ", clave_hash = ?, intentos_fallidos = 0, bloqueado_hasta = NULL";
        }
        try (PreparedStatement sentencia = base.prepareStatement(sql + " WHERE id_usuario = ?")) {
            sentencia.setString(1, nombre);
            sentencia.setString(2, correo);
            sentencia.setLong(3, rol);
            if (hash != null) {
                sentencia.setString(4, hash);
            }
            sentencia.setLong(hash == null ? 4 : 5, id);
            sentencia.executeUpdate();
        }
    }

    public void cambiarEstado(Connection base, long id, boolean activo) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement("UPDATE Usuario SET activo = ?, "
                + "version_acceso = version_acceso + 1, intentos_fallidos = 0, bloqueado_hasta = NULL WHERE id_usuario = ?")) {
            sentencia.setBoolean(1, activo);
            sentencia.setLong(2, id);
            sentencia.executeUpdate();
        }
    }

    public void registrarAccion(Connection base, long actor, String accion) throws SQLException {
        try (PreparedStatement sentencia = base.prepareStatement(
                "INSERT INTO RegistroBitacora (accion, id_usuario) VALUES (?, ?)")) {
            sentencia.setString(1, accion);
            sentencia.setLong(2, actor);
            sentencia.executeUpdate();
        }
    }
}
