package cl.gredasur.dao;

import cl.gredasur.model.Cliente;

import java.util.List;
import java.util.Optional;

/** Contrato de acceso a datos de Cliente: QUÉ se puede hacer, no CÓMO. */
public interface IClienteDAO {

    List<Cliente> listar() throws PersistenciaException;

    Optional<Cliente> buscarPorCodigo(String codigo) throws PersistenciaException;

    void insertar(Cliente cliente) throws PersistenciaException;
}
