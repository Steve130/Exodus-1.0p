package exodus.presentacion;

import exodus.aplicacion.ServicioAcceso;
import exodus.infraestructura.ConexionMySql;
import java.sql.SQLException;

public class CrearAdministrador {
    public static void main(String[] args) {
        try {
            ConexionMySql conexion = new ConexionMySql(variable("EXODUS_DB_URL"),
                    variable("EXODUS_DB_USER"), variable("EXODUS_DB_PASSWORD"));
            ServicioAcceso servicio = new ServicioAcceso(conexion);
            boolean creado = servicio.crearAdministradorInicial(variable("EXODUS_ADMIN_NOMBRE"),
                    variable("EXODUS_ADMIN_CORREO"), variable("EXODUS_ADMIN_CLAVE"));
            System.out.println(creado ? "Administrador inicial registrado correctamente."
                    : "Ya existe un administrador. No se modificó ninguna cuenta.");
        } catch (SQLException error) {
            System.err.println("No se pudo crear el administrador. Revise MySQL y si el correo ya existe.");
            System.exit(1);
        } catch (IllegalArgumentException | IllegalStateException error) {
            System.err.println(error.getMessage());
            System.exit(1);
        }
    }

    private static String variable(String nombre) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isEmpty()) {
            throw new IllegalArgumentException("Falta configurar " + nombre + ".");
        }
        return valor;
    }
}
