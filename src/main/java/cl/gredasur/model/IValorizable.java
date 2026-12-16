package cl.gredasur.model;

/**
 * Contrato común (C3): todo lo que se puede valorizar sabe calcular su valor.
 * Vajilla y Escultura lo cumplen cada una con su propia regla.
 */
public interface IValorizable {

    double calcularValor();
}
