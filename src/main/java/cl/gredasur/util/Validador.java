package cl.gredasur.util;

import cl.gredasur.model.ValidacionException;

/**
 * Validaciones reutilizables (C7). Aquí está la SOBRECARGA de métodos (IL 1.2):
 * rango(int...) valida un número y rango(String...) valida el texto de un campo
 * del formulario, lo convierte a número y luego reutiliza rango(int...).
 */
public final class Validador {

    private Validador() {
        // clase utilitaria: no se instancia
    }

    /** Dato obligatorio: no nulo ni vacío. Devuelve el texto sin espacios extremos. */
    public static String requerido(String valor, String campo) throws ValidacionException {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException("El campo \"" + campo + "\" es obligatorio.");
        }
        return valor.trim();
    }

    /** Dato obligatorio para objetos (fechas, selecciones de lista, etc.). */
    public static <T> T requerido(T valor, String campo) throws ValidacionException {
        if (valor == null) {
            throw new ValidacionException("Debe seleccionar un valor en \"" + campo + "\".");
        }
        return valor;
    }

    /** Rango numérico (versión int). */
    public static int rango(int valor, int min, int max, String campo) throws ValidacionException {
        if (valor < min || valor > max) {
            throw new ValidacionException(
                    "\"" + campo + "\" debe estar entre " + min + " y " + max + " (ingresó " + valor + ").");
        }
        return valor;
    }

    /** Rango numérico (versión String, sobrecargada): valida el texto escrito por el usuario. */
    public static int rango(String texto, int min, int max, String campo) throws ValidacionException {
        String limpio = requerido(texto, campo);
        int numero;
        try {
            numero = Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new ValidacionException("\"" + campo + "\" debe ser un número entero.");
        }
        return rango(numero, min, max, campo);
    }

    /** Formato con expresión regular (ej. CER-0001). */
    public static String formato(String valor, String regex, String campo, String ejemplo)
            throws ValidacionException {
        String limpio = requerido(valor, campo).toUpperCase();
        if (!limpio.matches(regex)) {
            throw new ValidacionException(
                    "\"" + campo + "\" no tiene el formato correcto. Ejemplo válido: " + ejemplo + ".");
        }
        return limpio;
    }

    /** Largo máximo de un texto (coincide con el VARCHAR de la BD). */
    public static String largoMaximo(String valor, int max, String campo) throws ValidacionException {
        if (valor.length() > max) {
            throw new ValidacionException("\"" + campo + "\" admite como máximo " + max + " caracteres.");
        }
        return valor;
    }
}
