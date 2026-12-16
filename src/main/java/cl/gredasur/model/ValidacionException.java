package cl.gredasur.model;

/**
 * Excepción propia (checked) que se lanza cuando un dato no cumple una regla.
 * El mensaje siempre indica QUÉ corregir, para mostrarlo tal cual al usuario (C7).
 */
public class ValidacionException extends Exception {

    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
