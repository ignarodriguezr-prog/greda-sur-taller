package cl.gredasur.dao;

/**
 * Envuelve los errores técnicos de la BD (SQLException) para que las capas
 * superiores no dependan de JDBC. El controlador solo muestra el mensaje.
 */
public class PersistenciaException extends Exception {

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
