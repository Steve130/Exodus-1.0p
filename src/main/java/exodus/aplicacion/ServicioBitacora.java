package exodus.aplicacion;

import exodus.dominio.RegistroBitacora;
import exodus.infraestructura.BitacoraDao;
import exodus.infraestructura.ConexionMySql;
import java.sql.SQLException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ServicioBitacora {
    private final ConexionMySql conexion;
    private final BitacoraDao bitacora = new BitacoraDao();

    public ServicioBitacora(ConexionMySql conexion) {
        this.conexion = conexion;
    }

    public List<RegistroBitacora> listar() throws SQLException {
        try (var base = conexion.abrir()) {
            return bitacora.listar(base);
        }
    }

    public void registrar(String accion, long idUsuario) throws SQLException {
        try (var base = conexion.abrir()) {
            bitacora.registrar(base, accion, idUsuario);
        }
    }
}
