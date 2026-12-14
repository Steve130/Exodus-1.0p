package exodus.aplicacion;

import exodus.infraestructura.ConexionMySql;
import exodus.infraestructura.UsuarioDao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PruebaAccesoMySql {
    public static void main(String[] args) throws Exception {
        ConexionMySql conexion = new ConexionMySql(System.getenv("EXODUS_DB_URL"),
                System.getenv("EXODUS_DB_USER"), System.getenv("EXODUS_DB_PASSWORD"));
        ServicioAcceso servicio = new ServicioAcceso(conexion);
        UsuarioDao dao = new UsuarioDao();
        String correo = "prueba-" + UUID.randomUUID() + "@exodus.example.invalid";
        String clave = UUID.randomUUID().toString().substring(0, 8);
        try (Connection base = conexion.abrir()) {
            base.setAutoCommit(false);
            try {
                long rol;
                try (PreparedStatement sentencia = base.prepareStatement("SELECT id_rol FROM Rol WHERE nombre = ?")) {
                    sentencia.setString(1, "Supervisor de bodega");
                    try (ResultSet fila = sentencia.executeQuery()) {
                        if (!fila.next()) {
                            throw new IllegalStateException("Ejecute el script de roles y permisos.");
                        }
                        rol = fila.getLong(1);
                    }
                }
                try (PreparedStatement sentencia = base.prepareStatement(
                        "INSERT INTO Usuario (nombre, correo, clave_hash, id_rol) VALUES (?, ?, ?, ?)")) {
                    sentencia.setString(1, "Cuenta ficticia de prueba");
                    sentencia.setString(2, correo);
                    sentencia.setString(3, new BCryptPasswordEncoder(12).encode(clave));
                    sentencia.setLong(4, rol);
                    sentencia.executeUpdate();
                }
                UsuarioDao.Cuenta cuenta = dao.buscarParaAcceso(base, correo).orElseThrow();
                long id = cuenta.usuario().id();
                comprobar(!cuenta.hash().equals(clave), "La contraseña no se guarda en texto plano");
                var acceso = servicio.autenticarEnTransaccion(base, correo, clave).orElseThrow();
                comprobar(acceso.usuario().id() == id, "Acceso con contraseña de ocho caracteres");
                comprobar(acceso.permisos().contains("REGISTRAR_MOVIMIENTOS")
                        && !acceso.permisos().contains("GESTIONAR_USUARIOS"), "Permisos del supervisor");
                comprobar(dao.tienePermiso(base, id, "REGISTRAR_MOVIMIENTOS")
                        && !dao.tienePermiso(base, id, "GESTIONAR_USUARIOS"), "Validación de permisos en MySQL");
                for (int intento = 1; intento <= 5; intento++) {
                    if (servicio.autenticarEnTransaccion(base, correo, "incorrecta").isPresent()) {
                        throw new AssertionError("Se aceptó una contraseña incorrecta.");
                    }
                    if (dao.buscarParaAcceso(base, correo).orElseThrow().intentos() != intento) {
                        throw new AssertionError("El contador no coincide con los intentos realizados.");
                    }
                }
                comprobar(dao.buscarParaAcceso(base, correo).orElseThrow().bloqueada(), "Bloqueo después de cinco intentos");
                comprobar(servicio.autenticarEnTransaccion(base, correo, clave).isEmpty(), "Acceso rechazado durante el bloqueo");
                // Se adelanta el vencimiento solo en la cuenta de prueba para no esperar 15 minutos.
                try (PreparedStatement sentencia = base.prepareStatement(
                        "UPDATE Usuario SET bloqueado_hasta = DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 1 SECOND) WHERE id_usuario = ?")) {
                    sentencia.setLong(1, id);
                    sentencia.executeUpdate();
                }
                comprobar(servicio.autenticarEnTransaccion(base, correo, clave).isPresent(), "Acceso después del bloqueo");
                comprobar(dao.buscarParaAcceso(base, correo).orElseThrow().intentos() == 0, "Reinicio de intentos tras el acceso");
                try (PreparedStatement sentencia = base.prepareStatement("UPDATE Usuario SET activo = FALSE WHERE id_usuario = ?")) {
                    sentencia.setLong(1, id);
                    sentencia.executeUpdate();
                }
                comprobar(servicio.autenticarEnTransaccion(base, correo, clave).isEmpty(), "Cuenta inactiva rechazada");
                comprobar(servicio.autenticarEnTransaccion(base, "movimientos@exodus.example.invalid", clave).isEmpty(),
                        "Usuario de demostración sin acceso");
                System.out.println("10 comprobaciones de acceso correctas.");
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
