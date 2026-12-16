package cl.gredasur.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Formatos de presentación para la vista (pesos chilenos y fechas dd-MM-yyyy). */
public final class Formato {

    private static final DecimalFormat PESOS;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    static {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols();
        simbolos.setGroupingSeparator('.');
        simbolos.setDecimalSeparator(',');
        PESOS = new DecimalFormat("$#,##0", simbolos);
    }

    private Formato() {
    }

    public static String moneda(double valor) {
        return PESOS.format(valor);
    }

    public static String fecha(LocalDate fecha) {
        return fecha == null ? "" : FECHA.format(fecha);
    }
}
