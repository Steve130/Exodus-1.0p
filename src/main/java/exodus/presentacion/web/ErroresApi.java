package exodus.presentacion.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(assignableTypes = ApiControlador.class)
public class ErroresApi {
    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, String>> datos(Exception error) {
        return respuesta(400, error instanceof IllegalArgumentException && !(error instanceof NumberFormatException)
                ? error.getMessage() : "Verifique los datos enviados.");
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, String>> permiso() {
        return respuesta(403, "No tiene permiso para realizar esta operación.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> estado(ResponseStatusException error) {
        return respuesta(error.getStatusCode().value(), error.getReason());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflicto() {
        return respuesta(409, "No se pudo completar la operación en el estado actual.");
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<Map<String, String>> base(SQLException error) {
        return switch (error.getErrorCode()) {
            case 1062 -> respuesta(409, "Ya existe un registro con esos datos.");
            case 1451, 1452 -> respuesta(409, "Verifique los registros asociados.");
            default -> respuesta(500, "No se pudo completar la operación en la base de datos.");
        };
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String, String>> archivo() {
        return respuesta(500, "No se pudo completar la operación con el archivo.");
    }

    private ResponseEntity<Map<String, String>> respuesta(int estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje == null ? "Datos no válidos." : mensaje));
    }
}
