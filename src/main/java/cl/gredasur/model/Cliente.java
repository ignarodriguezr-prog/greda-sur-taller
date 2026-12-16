package cl.gredasur.model;

import cl.gredasur.util.Validador;

/**
 * Entidad relacionada (C4). Un cliente puede tener varios encargos (1 a N):
 * cada EncargoCeramica guarda una referencia a su Cliente (colaboración entre objetos).
 */
public class Cliente {

    public static final String FORMATO_CODIGO = "^CLI-\\d{3}$";

    private String codigo;
    private String nombre;

    public Cliente(String codigo, String nombre) throws ValidacionException {
        setCodigo(codigo);
        setNombre(nombre);
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) throws ValidacionException {
        this.codigo = Validador.formato(codigo, FORMATO_CODIGO, "Código de cliente", "CLI-001");
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) throws ValidacionException {
        String limpio = Validador.requerido(nombre, "Nombre del cliente");
        this.nombre = Validador.largoMaximo(limpio, 80, "Nombre del cliente");
    }

    /** Lo que se ve en el ComboBox del formulario. */
    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }

    /** Dos clientes son el mismo si tienen el mismo código (útil para el ComboBox). */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) return true;
        if (!(otro instanceof Cliente)) return false;
        return codigo.equals(((Cliente) otro).codigo);
    }

    @Override
    public int hashCode() {
        return codigo.hashCode();
    }
}
