package exodus.presentacion.web;

import exodus.aplicacion.ServicioUsuarios;
import exodus.dominio.Usuario;
import exodus.dominio.UsuarioSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.SQLException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class UsuarioControlador {
    private final ServicioUsuarios servicio;

    public UsuarioControlador(ServicioUsuarios servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/usuarios")
    public String consultar(HttpServletRequest solicitud, HttpServletResponse respuesta, Authentication autenticacion) {
        respuesta.setHeader("Cache-Control", "no-store");
        if (!(autenticacion.getPrincipal() instanceof UsuarioSesion actor)) {
            return error(solicitud, respuesta, 403, "No tienes permisos para acceder a esta sección.");
        }
        try {
            solicitud.setAttribute("actorId", actor.id());
            solicitud.setAttribute("roles", servicio.listarRoles());
            String accion = parametro(solicitud, "accion");
            if (accion.equals("nuevo") || accion.equals("editar")) {
                if (accion.equals("editar")) {
                    Usuario usuario = servicio.buscar(id(solicitud)).orElse(null);
                    if (usuario == null || usuario.demostracion()) {
                        return error(solicitud, respuesta, 404, "Usuario no disponible para edición.");
                    }
                    solicitud.setAttribute("usuario", usuario);
                }
                return "usuario";
            }
            solicitud.setAttribute("usuarios", servicio.listar(parametro(solicitud, "buscar")));
            solicitud.setAttribute("mensaje", switch (parametro(solicitud, "resultado")) {
                case "registrado" -> "Usuario registrado correctamente.";
                case "actualizado" -> "Usuario actualizado correctamente.";
                case "activado" -> "Usuario activado correctamente.";
                case "desactivado" -> "Usuario desactivado correctamente.";
                default -> "";
            });
            return "usuarios";
        } catch (IllegalArgumentException e) {
            return error(solicitud, respuesta, 400, "Verifique los datos ingresados.");
        } catch (SQLException e) {
            return error(solicitud, respuesta, 500, "No se pudo consultar la base de datos.");
        }
    }

    @PostMapping("/usuarios")
    public String guardar(HttpServletRequest solicitud, HttpServletResponse respuesta, Authentication autenticacion) {
        if (!(autenticacion.getPrincipal() instanceof UsuarioSesion actor)) {
            return error(solicitud, respuesta, 403, "No tienes permisos para realizar esta operación.");
        }
        try {
            String resultado;
            switch (parametro(solicitud, "accion")) {
                case "registrar", "actualizar" -> {
                    boolean editar = parametro(solicitud, "accion").equals("actualizar");
                    String clave = solicitud.getParameter("clave");
                    servicio.guardar(actor, editar ? id(solicitud) : 0, parametro(solicitud, "nombre"),
                            parametro(solicitud, "correo"), Long.parseLong(parametro(solicitud, "rol")),
                            clave == null ? "" : clave);
                    resultado = editar ? "actualizado" : "registrado";
                }
                case "activar", "desactivar" -> {
                    boolean activo = parametro(solicitud, "accion").equals("activar");
                    servicio.cambiarEstado(actor, id(solicitud), activo);
                    resultado = activo ? "activado" : "desactivado";
                }
                default -> throw new IllegalArgumentException("Operación no válida.");
            }
            return "redirect:/usuarios?resultado=" + resultado;
        } catch (NumberFormatException e) {
            return error(solicitud, respuesta, 400, "Verifique el identificador y el rol.");
        } catch (IllegalArgumentException e) {
            return error(solicitud, respuesta, 400, e.getMessage());
        } catch (SecurityException e) {
            return error(solicitud, respuesta, 403, e.getMessage());
        } catch (SQLException e) {
            return error(solicitud, respuesta, e.getErrorCode() == 1062 ? 409 : 500,
                    e.getErrorCode() == 1062 ? "Ya existe un usuario con ese correo." : "No se pudo guardar el usuario.");
        }
    }

    private long id(HttpServletRequest solicitud) {
        long id = Long.parseLong(parametro(solicitud, "id"));
        if (id <= 0) {
            throw new IllegalArgumentException("Identificador no válido.");
        }
        return id;
    }

    private String parametro(HttpServletRequest solicitud, String nombre) {
        String valor = solicitud.getParameter(nombre);
        return valor == null ? "" : valor.strip();
    }

    private String error(HttpServletRequest solicitud, HttpServletResponse respuesta, int estado, String mensaje) {
        respuesta.setStatus(estado);
        solicitud.setAttribute("error", mensaje);
        solicitud.setAttribute("volverUsuarios", true);
        return "error";
    }
}
