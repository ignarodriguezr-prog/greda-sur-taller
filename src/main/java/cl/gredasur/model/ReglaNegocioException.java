package cl.gredasur.model;

/**
 * Se lanza cuando los datos son válidos, pero la operación viola una regla del negocio
 * (ej. R1: editar un encargo Cerrado, o un código repetido).
 */
public class ReglaNegocioException extends Exception {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
