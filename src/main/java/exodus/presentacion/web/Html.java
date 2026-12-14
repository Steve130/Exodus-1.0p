package exodus.presentacion.web;

import java.util.List;

public class Html {
    private Html() { }

    // Evita que los datos ingresados se interpreten como código HTML.
    public static String texto(Object valor) {
        if (valor == null) {
            return "";
        }
        return valor.toString().replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String idCatalogo(String registro) {
        return registro.split(" - ", 2)[0];
    }

    public static String nombreCatalogo(String registro) {
        String[] partes = registro.split(" - ", 2);
        return partes.length == 2 ? partes[1] : registro;
    }

    public static String nombreCatalogo(List<String> registros, long id) {
        for (String registro : registros) {
            if (idCatalogo(registro).equals(Long.toString(id))) {
                return nombreCatalogo(registro);
            }
        }
        return Long.toString(id);
    }

    public static String nombrePermiso(String permiso) {
        return switch (permiso) {
            case "CONSULTAR_INVENTARIO" -> "Consultar inventario";
            case "REGISTRAR_PRODUCTOS" -> "Registrar productos";
            case "EDITAR_PRODUCTOS" -> "Editar productos";
            case "ELIMINAR_PRODUCTOS" -> "Eliminar productos";
            case "REGISTRAR_MOVIMIENTOS" -> "Registrar movimientos";
            case "CONSULTAR_ALERTAS" -> "Consultar alertas";
            case "GESTIONAR_USUARIOS" -> "Gestionar usuarios";
            case "GENERAR_REPORTES" -> "Generar reportes";
            case "GESTIONAR_RESPALDOS" -> "Gestionar respaldos";
            case "CONSULTAR_BITACORA" -> "Consultar bitácora";
            default -> permiso;
        };
    }
}
