package cl.gredasur.model;

/**
 * Lista cerrada de estados (C6), declarados en el orden del caso.
 * El orden de declaración (ordinal) es el que usa la regla R1.
 */
public enum EstadoEncargo {

    REGISTRADO("Registrado"),
    EN_PROCESO("En proceso"),
    LISTO("Listo"),
    CERRADO("Cerrado");

    private final String etiqueta;

    EstadoEncargo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** R1: el siguiente estado en el orden, o null si ya es el último. */
    public EstadoEncargo siguiente() {
        EstadoEncargo[] todos = values();
        int posicion = ordinal() + 1;
        if (posicion < todos.length) {
            return todos[posicion];
        }
        return null;
    }

    public boolean esUltimo() {
        return siguiente() == null;
    }

    /** R1: solo se permite quedarse igual o pasar al siguiente. */
    public boolean puedeCambiarA(EstadoEncargo nuevo) {
        return nuevo == this || nuevo == siguiente();
    }

    /** Convierte el texto guardado en la BD (ej. "EN_PROCESO") al enum. */
    public static EstadoEncargo desdeBD(String valor) {
        return valueOf(valor);
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
