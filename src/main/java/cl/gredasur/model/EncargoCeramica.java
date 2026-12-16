package cl.gredasur.model;

import cl.gredasur.util.Validador;

import java.time.LocalDate;

/**
 * Elemento principal (C1). Es ABSTRACTA: no existe un "encargo genérico",
 * solo Vajilla o Escultura. Aquí van los datos comunes a ambos tipos.
 *
 * Implementa IValorizable, pero deja calcularValor() sin implementar:
 * cada subclase lo resuelve con su propia regla (polimorfismo, C2).
 */
public abstract class EncargoCeramica implements IValorizable {

    public static final String FORMATO_CODIGO = "^CER-\\d{4}$";
    public static final int UNIDADES_MIN = 1;
    public static final int UNIDADES_MAX = 20;

    private String codigo;
    private String descripcion;
    private LocalDate fechaRegistro;
    private int unidades;
    private EstadoEncargo estado;
    private Cliente cliente;

    /** Constructor para un encargo NUEVO: siempre parte en el primer estado (C6). */
    protected EncargoCeramica(String codigo, String descripcion, LocalDate fechaRegistro,
                              int unidades, Cliente cliente) throws ValidacionException {
        this(codigo, descripcion, fechaRegistro, unidades, EstadoEncargo.REGISTRADO, cliente);
    }

    /** Constructor completo (sobrecargado): se usa al leer desde la BD, con su estado guardado. */
    protected EncargoCeramica(String codigo, String descripcion, LocalDate fechaRegistro,
                              int unidades, EstadoEncargo estado, Cliente cliente) throws ValidacionException {
        // El código se asigna solo aquí: no hay setCodigo público, así no se puede modificar (C5).
        this.codigo = Validador.formato(codigo, FORMATO_CODIGO, "Código", "CER-0001");
        setDescripcion(descripcion);
        setFechaRegistro(fechaRegistro);
        setUnidades(unidades);
        this.estado = Validador.requerido(estado, "Estado");
        setCliente(cliente);
    }

    /** Nombre del tipo para la tabla y la BD ("Vajilla" / "Escultura"). */
    public abstract String getTipo();

    // ----------------- getters y setters con validación -----------------

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) throws ValidacionException {
        String limpio = Validador.requerido(descripcion, "Descripción");
        this.descripcion = Validador.largoMaximo(limpio, 150, "Descripción");
    }

    public LocalDate getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDate fechaRegistro) throws ValidacionException {
        Validador.requerido(fechaRegistro, "Fecha de registro");
        if (fechaRegistro.isAfter(LocalDate.now())) {
            throw new ValidacionException("La fecha de registro no puede ser futura.");
        }
        this.fechaRegistro = fechaRegistro;
    }

    public int getUnidades() {
        return unidades;
    }

    public void setUnidades(int unidades) throws ValidacionException {
        this.unidades = Validador.rango(unidades, UNIDADES_MIN, UNIDADES_MAX, "Unidades solicitadas");
    }

    public EstadoEncargo getEstado() {
        return estado;
    }

    /** R1: el estado solo puede quedarse igual o avanzar al siguiente. */
    public void setEstado(EstadoEncargo nuevo) throws ValidacionException {
        Validador.requerido(nuevo, "Estado");
        if (!estado.puedeCambiarA(nuevo)) {
            throw new ValidacionException("El estado solo puede avanzar de \"" + estado
                    + "\" a \"" + estado.siguiente() + "\".");
        }
        this.estado = nuevo;
    }

    /** R1: avanza un paso. Lanza excepción si ya está Cerrado. */
    public void avanzarEstado() throws ValidacionException {
        if (estado.esUltimo()) {
            throw new ValidacionException("El encargo " + codigo + " ya está Cerrado y no puede avanzar.");
        }
        this.estado = estado.siguiente();
    }

    /** R1: un encargo en el último estado no se edita ni se elimina. */
    public boolean esModificable() {
        return !estado.esUltimo();
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) throws ValidacionException {
        this.cliente = Validador.requerido(cliente, "Cliente");
    }

    @Override
    public String toString() {
        return codigo + " (" + getTipo() + ") - " + descripcion;
    }
}
