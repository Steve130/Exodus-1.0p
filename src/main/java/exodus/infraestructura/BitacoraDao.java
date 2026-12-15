package exodus.infraestructura;

import exodus.dominio.RegistroBitacora;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BitacoraDao {
    public void registrar(Connection base, String accion, long idUsuario) throws SQLException {
        try (var consulta = base.prepareStatement("INSERT INTO RegistroBitacora (accion, id_usuario) VALUES (?, ?)")) {
            consulta.setString(1, accion);
            consulta.setLong(2, idUsuario);
            consulta.executeUpdate();
        }
    }

    public List<RegistroBitacora> listar(Connection base) throws SQLException {
        List<RegistroBitacora> registros = new ArrayList<>();
        String sql = "SELECT b.id_registro, b.accion, b.fecha, u.correo FROM RegistroBitacora b "
                + "JOIN Usuario u ON b.id_usuario = u.id_usuario ORDER BY b.fecha DESC, b.id_registro DESC";
        try (var consulta = base.prepareStatement(sql); var resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                registros.add(new RegistroBitacora(resultado.getLong("id_registro"), resultado.getString("accion"),
                        resultado.getTimestamp("fecha").toLocalDateTime(), resultado.getString("correo")));
            }
        }
        return registros;
    }
}
