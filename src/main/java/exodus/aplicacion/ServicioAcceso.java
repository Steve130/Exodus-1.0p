package exodus.aplicacion;

import exodus.dominio.UsuarioSesion;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.UsuarioDao;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class ServicioAcceso {
    private static final int LIMITE_INTENTOS = 5;
    private final ConexionMySql conexion;
    private final UsuarioDao usuarios = new UsuarioDao();
    private final BCryptPasswordEncoder cifrado = new BCryptPasswordEncoder(12);
    private final String hashPrueba = cifrado.encode(UUID.randomUUID().toString());

    public record Acceso(UsuarioSesion usuario, List<String> permisos) { }

    public ServicioAcceso(ConexionMySql conexion) {
        this.conexion = conexion;
    }

    public Optional<Acceso> autenticar(String correo, String clave) throws SQLException {
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                Optional<Acceso> acceso = autenticarEnTransaccion(base, correo, clave);
                // Los intentos fallidos también se guardan en la base de datos.
                base.commit();
                return acceso;
            } catch (SQLException | RuntimeException error) {
                base.rollback();
                throw error;
            }
        }
    }

    Optional<Acceso> autenticarEnTransaccion(Connection base, String correo, String clave) throws SQLException {
        if (base.getAutoCommit()) {
            throw new IllegalStateException("Se necesita una transacción para comprobar el acceso.");
        }
        String correoNormalizado = correo.strip().toLowerCase(Locale.ROOT);
        boolean claveValida = !clave.isEmpty() && clave.getBytes(StandardCharsets.UTF_8).length <= 72;
        Optional<UsuarioDao.Cuenta> resultado = correoNormalizado.length() <= 120
                ? usuarios.buscarParaAcceso(base, correoNormalizado) : Optional.empty();
        if (resultado.isEmpty()) {
            if (claveValida) {
                cifrado.matches(clave, hashPrueba);
            }
            return Optional.empty();
        }
        UsuarioDao.Cuenta cuenta = resultado.orElseThrow();
        List<String> permisos = usuarios.listarPermisos(base, cuenta.idRol());
        if (!cuenta.activa() || cuenta.bloqueada() || permisos.isEmpty()
                || "movimientos@exodus.example.invalid".equalsIgnoreCase(cuenta.usuario().correo())) {
            return Optional.empty();
        }
        if (!claveValida || !cifrado.matches(clave, cuenta.hash())) {
            int intentos = cuenta.teniaBloqueo() ? 1 : cuenta.intentos() + 1;
            usuarios.registrarFallos(base, cuenta.usuario().id(), intentos, intentos >= LIMITE_INTENTOS);
            return Optional.empty();
        }
        usuarios.registrarFallos(base, cuenta.usuario().id(), 0, false);
        return Optional.of(new Acceso(cuenta.usuario(), List.copyOf(permisos)));
    }

    public boolean crearAdministradorInicial(String nombre, String correo, String clave) throws SQLException {
        String nombreLimpio = validarNombre(nombre);
        String correoLimpio = validarCorreo(correo);
        validarClave(clave);
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                boolean creado = usuarios.crearAdministradorInicial(base, nombreLimpio, correoLimpio,
                        cifrado.encode(clave));
                base.commit();
                return creado;
            } catch (SQLException | RuntimeException error) {
                base.rollback();
                throw error;
            }
        }
    }

    public static String validarNombre(String nombre) {
        String limpio = nombre.strip();
        if (limpio.isEmpty() || limpio.length() > 100) {
            throw new IllegalArgumentException("Verifique el nombre del usuario.");
        }
        return limpio;
    }

    public static String validarCorreo(String correo) {
        String limpio = correo.strip().toLowerCase(Locale.ROOT);
        if (limpio.length() > 120 || !limpio.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                || "movimientos@exodus.example.invalid".equals(limpio)) {
            throw new IllegalArgumentException("Verifique el correo del usuario.");
        }
        return limpio;
    }

    public static void validarClave(String clave) {
        if (clave.length() < 8 || clave.isBlank() || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres y máximo 72 bytes.");
        }
    }

    public boolean sesionVigente(UsuarioSesion usuario, List<String> permisos) throws SQLException {
        try (Connection base = conexion.abrir()) {
            var resultado = usuarios.buscarParaSesion(base, usuario.correo());
            if (resultado.isEmpty()) {
                return false;
            }
            var cuenta = resultado.orElseThrow();
            return cuenta.activa() && !cuenta.bloqueada() && cuenta.usuario().equals(usuario)
                    && usuarios.listarPermisos(base, cuenta.idRol()).equals(permisos);
        }
    }
}
