package cl.gredasur.model;

import cl.gredasur.util.Validador;

import java.time.LocalDate;

/** Tipo Vajilla (C1): datos propios = piezas por unidad y esmalte. */
public class Vajilla extends EncargoCeramica {

    public static final String TIPO = "Vajilla";
    public static final int PIEZAS_MIN = 2;
    public static final int PIEZAS_MAX = 12;
    public static final double VALOR_POR_PIEZA = 4000;
    public static final double RECARGO_TEXTURADO_POR_UNIDAD = 2000;

    private int piezasPorUnidad;
    private Esmalte esmalte;

    /** Encargo nuevo (estado Registrado). */
    public Vajilla(String codigo, String descripcion, LocalDate fechaRegistro, int unidades,
                   Cliente cliente, int piezasPorUnidad, Esmalte esmalte) throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, unidades, cliente);
        setPiezasPorUnidad(piezasPorUnidad);
        setEsmalte(esmalte);
    }

    /** Encargo leído desde la BD (con su estado). */
    public Vajilla(String codigo, String descripcion, LocalDate fechaRegistro, int unidades,
                   EstadoEncargo estado, Cliente cliente, int piezasPorUnidad, Esmalte esmalte)
            throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, unidades, estado, cliente);
        setPiezasPorUnidad(piezasPorUnidad);
        setEsmalte(esmalte);
    }

    /**
     * C2 Vajilla: $4.000 por pieza x unidades, + $2.000 por unidad si el esmalte es texturado.
     * Total de piezas = piezas por unidad x unidades solicitadas.
     */
    @Override
    public double calcularValor() {
        double valor = VALOR_POR_PIEZA * piezasPorUnidad * getUnidades();
        if (esmalte == Esmalte.TEXTURADO) {
            valor += RECARGO_TEXTURADO_POR_UNIDAD * getUnidades();
        }
        return valor;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    public int getPiezasPorUnidad() {
        return piezasPorUnidad;
    }

    public void setPiezasPorUnidad(int piezasPorUnidad) throws ValidacionException {
        this.piezasPorUnidad = Validador.rango(piezasPorUnidad, PIEZAS_MIN, PIEZAS_MAX, "Piezas por unidad");
    }

    public Esmalte getEsmalte() {
        return esmalte;
    }

    public void setEsmalte(Esmalte esmalte) throws ValidacionException {
        this.esmalte = Validador.requerido(esmalte, "Esmalte");
    }
}
