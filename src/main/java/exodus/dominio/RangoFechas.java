package exodus.dominio;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public record RangoFechas(LocalDate desde, LocalDate hasta) {
    public RangoFechas {
        LocalDate hoy = LocalDate.now();

        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial no puede superar la final.");
        }

        if ((desde != null && desde.isAfter(hoy))
                || (hasta != null && hasta.isAfter(hoy))) {
            throw new IllegalArgumentException("Las fechas no pueden ser futuras.");
        }
    }

    public static RangoFechas leer(String desde, String hasta) {
        try {
            return new RangoFechas(fecha(desde), fecha(hasta));
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Ingrese fechas válidas.");
        }
    }

    private static LocalDate fecha(String valor) {
        return valor == null || valor.isBlank() ? null : LocalDate.parse(valor);
    }

    public boolean activo() {
        return desde != null || hasta != null;
    }

    public boolean contiene(LocalDate fecha) {
        return (desde == null || !fecha.isBefore(desde))
                && (hasta == null || !fecha.isAfter(hasta));
    }
}