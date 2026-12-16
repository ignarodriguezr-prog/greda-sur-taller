package cl.gredasur.model;

import cl.gredasur.util.Validador;

import java.time.LocalDate;

/** Tipo Escultura (C1): datos propios = altura en cm y complejidad. */
public class Escultura extends EncargoCeramica {

    public static final String TIPO = "Escultura";
    public static final int ALTURA_MIN = 10;
    public static final int ALTURA_MAX = 80;
    public static final int COMPLEJIDAD_MIN = 1;
    public static final int COMPLEJIDAD_MAX = 3;
    public static final double VALOR_POR_CM = 8000;
    public static final double VALOR_POR_NIVEL = 5000;

    private int alturaCm;
    private int complejidad;

    /** Encargo nuevo (estado Registrado). */
    public Escultura(String codigo, String descripcion, LocalDate fechaRegistro, int unidades,
                     Cliente cliente, int alturaCm, int complejidad) throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, unidades, cliente);
        setAlturaCm(alturaCm);
        setComplejidad(complejidad);
    }

    /** Encargo leído desde la BD (con su estado). */
    public Escultura(String codigo, String descripcion, LocalDate fechaRegistro, int unidades,
                     EstadoEncargo estado, Cliente cliente, int alturaCm, int complejidad)
            throws ValidacionException {
        super(codigo, descripcion, fechaRegistro, unidades, estado, cliente);
        setAlturaCm(alturaCm);
        setComplejidad(complejidad);
    }

    /** C2 Escultura: ($8.000 x cm de altura + $5.000 x nivel de complejidad) x unidades. */
    @Override
    public double calcularValor() {
        return (VALOR_POR_CM * alturaCm + VALOR_POR_NIVEL * complejidad) * getUnidades();
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    public int getAlturaCm() {
        return alturaCm;
    }

    public void setAlturaCm(int alturaCm) throws ValidacionException {
        this.alturaCm = Validador.rango(alturaCm, ALTURA_MIN, ALTURA_MAX, "Altura (cm)");
    }

    public int getComplejidad() {
        return complejidad;
    }

    public void setComplejidad(int complejidad) throws ValidacionException {
        this.complejidad = Validador.rango(complejidad, COMPLEJIDAD_MIN, COMPLEJIDAD_MAX, "Complejidad");
    }
}
