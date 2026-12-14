package exodus.aplicacion;

import exodus.infraestructura.AdministracionUsuarioDao;
import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.UsuarioDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PruebaUsuariosMySql {
    public static void main(String[] args) throws Exception {
        ConexionMySql conexion = new ConexionMySql(System.getenv("EXODUS_DB_URL"),
                System.getenv("EXODUS_DB_USER"), System.getenv("EXODUS_DB_PASSWORD"));
        ServicioUsuarios servicio = new ServicioUsuarios(conexion);
        ServicioAcceso acceso = new ServicioAcceso(conexion);
        AdministracionUsuarioDao usuarios = new AdministracionUsuarioDao();
        UsuarioDao dao = new UsuarioDao();
        String correoAdmin = UUID.randomUUID() + "@example.com";
        String correo = UUID.randomUUID() + "@example.com";
        String clave = UUID.randomUUID().toString().substring(0, 8);
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                long administrador = usuarios.bloquearRolAdministrador(base);
                long supervisor = usuarios.listarRoles(base).stream().filter(r -> r.nombre().equals("Supervisor de bodega"))
                        .findFirst().orElseThrow().id();
                long gerente = usuarios.listarRoles(base).stream().filter(r -> r.nombre().equals("Gerente de logística"))
                        .findFirst().orElseThrow().id();
                long idAdmin = usuarios.registrar(base, "Administrador ficticio", correoAdmin,
                        new BCryptPasswordEncoder(12).encode(clave), administrador);
                var actor = dao.buscarParaAcceso(base, correoAdmin).orElseThrow().usuario();
                servicio.guardarEnTransaccion(base, actor, 0, "Usuario ficticio", correo, supervisor, clave);
                var cuenta = dao.buscarParaAcceso(base, correo).orElseThrow();
                long id = cuenta.usuario().id();
                comprobar(cuenta.activa() && cuenta.idRol() == supervisor, "Registro y asignación de rol");
                comprobar(acceso.autenticarEnTransaccion(base, correo, clave).isPresent(), "Acceso con contraseña de ocho caracteres");
                try {
                    servicio.guardarEnTransaccion(base, actor, 0, "Duplicado", correo, supervisor, clave);
                    throw new AssertionError("Se aceptó el correo duplicado.");
                } catch (SQLException error) {
                    comprobar(error.getErrorCode() == 1062, "Correo duplicado rechazado");
                }
                try {
                    servicio.guardarEnTransaccion(base, actor, 0, "Inválido", correo, supervisor, "corta");
                    throw new AssertionError("Se aceptó una contraseña corta.");
                } catch (IllegalArgumentException esperado) {
                    comprobar(true, "Contraseña corta rechazada");
                }
                servicio.guardarEnTransaccion(base, actor, id, "Usuario editado", correo, gerente, "");
                var editada = dao.buscarParaAcceso(base, correo).orElseThrow();
                comprobar(editada.usuario().nombre().equals("Usuario editado") && editada.idRol() == gerente,
                        "Modificación de datos y rol");
                comprobar(editada.hash().equals(cuenta.hash()) && editada.usuario().version() > cuenta.usuario().version(),
                        "Se conserva la contraseña y cambia la versión de acceso");
                comprobar(!dao.listarPermisos(base, gerente).contains("REGISTRAR_MOVIMIENTOS"), "Permisos del nuevo rol");
                servicio.cambiarEstadoEnTransaccion(base, actor, id, false);
                comprobar(acceso.autenticarEnTransaccion(base, correo, clave).isEmpty(), "Cuenta desactivada sin acceso");
                servicio.cambiarEstadoEnTransaccion(base, actor, id, true);
                comprobar(acceso.autenticarEnTransaccion(base, correo, clave).isPresent(), "Reactivación de cuenta");
                try {
                    servicio.cambiarEstadoEnTransaccion(base, actor, idAdmin, false);
                    throw new AssertionError("Se permitió la desactivación propia.");
                } catch (IllegalArgumentException esperado) {
                    comprobar(true, "Protección de la propia cuenta administrativa");
                }
                try (PreparedStatement sentencia = base.prepareStatement(
                        "SELECT COUNT(*) FROM RegistroBitacora WHERE id_usuario = ?")) {
                    sentencia.setLong(1, idAdmin);
                    try (ResultSet fila = sentencia.executeQuery()) {
                        comprobar(fila.next() && fila.getInt(1) == 4, "Cuatro operaciones registradas en bitácora");
                    }
                }
                System.out.println("11 comprobaciones de usuarios correctas.");
            } finally {
                base.rollback();
                System.out.println("Transacción de prueba revertida.");
            }
        }
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
        System.out.println("OK: " + mensaje);
    }
}
