package exodus.aplicacion;

import exodus.dominio.Rol;
import exodus.dominio.Usuario;
import exodus.dominio.UsuarioSesion;
import exodus.infraestructura.AdministracionUsuarioDao;
import exodus.infraestructura.BitacoraDao;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.UsuarioDao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class ServicioUsuarios {
    private final ConexionMySql conexion;
    private final AdministracionUsuarioDao usuarios = new AdministracionUsuarioDao();
    private final BitacoraDao bitacora = new BitacoraDao();
    private final BCryptPasswordEncoder cifrado = new BCryptPasswordEncoder(12);

    public ServicioUsuarios(ConexionMySql conexion) {
        this.conexion = conexion;
    }

    public List<Usuario> listar(String buscar) throws SQLException {
        String texto = buscar.strip().toLowerCase(Locale.ROOT);
        try (Connection base = conexion.abrir()) {
            return usuarios.listar(base).stream().filter(u -> u.nombre().toLowerCase(Locale.ROOT).contains(texto)
                    || u.correo().toLowerCase(Locale.ROOT).contains(texto)).toList();
        }
    }

    public List<Rol> listarRoles() throws SQLException {
        try (Connection base = conexion.abrir()) {
            return usuarios.listarRoles(base);
        }
    }

    public Optional<Usuario> buscar(long id) throws SQLException {
        try (Connection base = conexion.abrir()) {
            return usuarios.buscar(base, id, false);
        }
    }

    public void guardar(UsuarioSesion actor, long id, String nombre, String correo, long rol, String clave)
            throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                guardarEnTransaccion(base, actor, id, nombre, correo, rol, clave);
                base.commit();
            } catch (SQLException | RuntimeException error) {
                base.rollback();
                throw error;
            }
        }
    }

    void guardarEnTransaccion(Connection base, UsuarioSesion actor, long id, String nombre, String correo,
            long rol, String clave) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para guardar usuarios.");
        }
        String nombreLimpio = ServicioAcceso.validarNombre(nombre);
        String correoLimpio = ServicioAcceso.validarCorreo(correo);
        String hash = null;
        if (id == 0 || !clave.isEmpty()) {
            ServicioAcceso.validarClave(clave);
            hash = cifrado.encode(clave);
        }
        long rolAdmin = prepararOperacion(base, actor);
        if (usuarios.listarRoles(base).stream().noneMatch(r -> r.id() == rol)) {
            throw new IllegalArgumentException("Seleccione un rol válido.");
        }
        if (id == 0) {
            long nuevo = usuarios.registrar(base, nombreLimpio, correoLimpio, hash, rol);
            bitacora.registrar(base, "Registro de usuario ID " + nuevo, actor.id());
        } else {
            Usuario anterior = obtenerEditable(base, id);
            if (id == actor.id() && anterior.idRol() != rol) {
                throw new IllegalArgumentException("No puedes cambiar tu propio rol.");
            }
            if (anterior.activo() && anterior.idRol() == rolAdmin && rol != rolAdmin) {
                protegerUltimoAdministrador(base, rolAdmin, id);
            }
            usuarios.actualizar(base, id, nombreLimpio, correoLimpio, rol, hash);
            bitacora.registrar(base, "Modificación de usuario ID " + id, actor.id());
        }
    }

    public void cambiarEstado(UsuarioSesion actor, long id, boolean activo) throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                cambiarEstadoEnTransaccion(base, actor, id, activo);
                base.commit();
            } catch (SQLException | RuntimeException error) {
                base.rollback();
                throw error;
            }
        }
    }

    void cambiarEstadoEnTransaccion(Connection base, UsuarioSesion actor, long id, boolean activo) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para cambiar el estado.");
        }
        long rolAdmin = prepararOperacion(base, actor);
        Usuario anterior = obtenerEditable(base, id);
        if (!activo && id == actor.id()) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
        }
        if (!activo && anterior.activo() && anterior.idRol() == rolAdmin) {
            protegerUltimoAdministrador(base, rolAdmin, id);
        }
        if (anterior.activo() != activo) {
            usuarios.cambiarEstado(base, id, activo);
            bitacora.registrar(base, (activo ? "Activación" : "Desactivación")
                    + " de usuario ID " + id, actor.id());
        }
    }

    private long prepararOperacion(Connection base, UsuarioSesion actor) throws SQLException {
        // Todas las modificaciones se coordinan con el rol administrador para conservar al menos uno activo.
        long rolAdmin = usuarios.bloquearRolAdministrador(base);
        UsuarioDao dao = new UsuarioDao();
        var cuenta = dao.buscarParaAcceso(base, actor.correo());
        if (cuenta.isEmpty() || !cuenta.orElseThrow().activa() || cuenta.orElseThrow().bloqueada()
                || !cuenta.orElseThrow().usuario().equals(actor)
                || !dao.listarPermisos(base, cuenta.orElseThrow().idRol()).contains("GESTIONAR_USUARIOS")) {
            throw new SecurityException("No tienes permisos para realizar esta operación.");
        }
        return rolAdmin;
    }

    private Usuario obtenerEditable(Connection base, long id) throws SQLException {
        Usuario usuario = usuarios.buscar(base, id, true)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        if (usuario.demostracion()) {
            throw new IllegalArgumentException("La cuenta de demostración se conserva para el historial.");
        }
        return usuario;
    }

    private void protegerUltimoAdministrador(Connection base, long rol, long id) throws SQLException {
        if (!usuarios.existeOtroAdministrador(base, rol, id)) {
            throw new IllegalArgumentException("Debe permanecer al menos un administrador activo.");
        }
    }
}
