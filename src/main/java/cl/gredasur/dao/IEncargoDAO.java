package cl.gredasur.dao;

import cl.gredasur.model.EncargoCeramica;

import java.util.List;
import java.util.Optional;

/**
 * Contrato de acceso a datos de los encargos (IL 2.7 / 3.4).
 * Trabaja con el tipo abstracto EncargoCeramica: sirve para Vajilla y Escultura.
 */
public interface IEncargoDAO {

    List<EncargoCeramica> listar() throws PersistenciaException;

    Optional<EncargoCeramica> buscarPorCodigo(String codigo) throws PersistenciaException;

    void insertar(EncargoCeramica encargo) throws PersistenciaException;

    void actualizar(EncargoCeramica encargo) throws PersistenciaException;

    void eliminar(String codigo) throws PersistenciaException;

    /** Mayor código registrado (ej. "CER-0004"), o vacío si no hay encargos. */
    Optional<String> ultimoCodigo() throws PersistenciaException;
}
