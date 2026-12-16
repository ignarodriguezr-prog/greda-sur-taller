package cl.gredasur.model;

/** Lista cerrada de esmaltes para Vajilla (C7: datos de opciones). */
public enum Esmalte {

    MATE("Mate"),
    BRILLANTE("Brillante"),
    TEXTURADO("Texturado");

    private final String etiqueta;

    Esmalte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
