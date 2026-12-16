package cl.gredasur.repository;

import cl.gredasur.dao.ClienteDAOMySQL;
import cl.gredasur.dao.EncargoDAOMySQL;
import cl.gredasur.dao.IClienteDAO;
import cl.gredasur.dao.IEncargoDAO;
import cl.gredasur.dao.PersistenciaException;
import cl.gredasur.model.Cliente;
import cl.gredasur.model.EncargoCeramica;
import cl.gredasur.model.EstadoEncargo;
import cl.gredasur.model.ReglaNegocioException;
import cl.gredasur.model.ValidacionException;

import java.util.List;
import java.util.Optional;

/**
 * Repository (IL 2.7 / 3.4): centraliza TODAS las operaciones de gestión.
 * Los controladores solo conocen esta clase; nunca usan un DAO ni JDBC directamente.
 *
 * Depende de las INTERFACES IEncargoDAO / IClienteDAO, no de MySQL:
 * si mañana se cambia a Oracle, se crea otra implementación y esta clase no cambia.
 *
 * Aquí se aplican las reglas que requieren consultar la BD:
 * código único (C5) y avance de estado / bloqueo de Cerrado (R1).
 */
public class EncargoRepository {

    private final IEncargoDAO encargoDAO;
    private final IClienteDAO clienteDAO;

    /** Uso normal: implementaciones MySQL. */
    public EncargoRepository() {
        this(new EncargoDAOMySQL(), new ClienteDAOMySQL());
    }

    /** Constructor sobrecargado: permite inyectar otras implementaciones (otra BD, pruebas). */
    public EncargoRepository(IEncargoDAO encargoDAO, IClienteDAO clienteDAO) {
        this.encargoDAO = encargoDAO;
        this.clienteDAO = clienteDAO;
    }

    // ----------------------------------------------------------- consultas

    public List<EncargoCeramica> listarEncargos() throws PersistenciaException {
        return encargoDAO.listar();
    }

    public List<Cliente> listarClientes() throws PersistenciaException {
        return clienteDAO.listar();
    }

    /** Sugerencia de código para un encargo nuevo: el último + 1 (CER-0004 → CER-0005). */
    public String siguienteCodigo() throws PersistenciaException {
        Optional<String> ultimo = encargoDAO.ultimoCodigo();
        int numero = 1;
        if (ultimo.isPresent()) {
            numero = Integer.parseInt(ultimo.get().substring(4)) + 1;
        }
        return String.format("CER-%04d", numero);
    }

    // ------------------------------------------------------------ registrar

    /**
     * RF1: registra un encargo. Si clienteNuevo es true, primero registra al cliente
     * (el que se escribió en el mismo formulario).
     */
    public void registrar(EncargoCeramica encargo, boolean clienteNuevo)
            throws PersistenciaException, ReglaNegocioException {
        if (encargoDAO.buscarPorCodigo(encargo.getCodigo()).isPresent()) {
            throw new ReglaNegocioException("Ya existe un encargo con el código " + encargo.getCodigo()
                    + ". El código no puede repetirse.");
        }
        if (encargo.getEstado() != EstadoEncargo.REGISTRADO) {
            throw new ReglaNegocioException("Todo encargo nuevo debe comenzar en estado Registrado.");
        }
        if (clienteNuevo) {
            registrarCliente(encargo.getCliente());
        }
        encargoDAO.insertar(encargo);
    }

    public void registrarCliente(Cliente cliente) throws PersistenciaException, ReglaNegocioException {
        if (clienteDAO.buscarPorCodigo(cliente.getCodigo()).isPresent()) {
            throw new ReglaNegocioException("Ya existe un cliente con el código " + cliente.getCodigo()
                    + ". Selecciónelo de la lista o use otro código.");
        }
        clienteDAO.insertar(cliente);
    }

    // ------------------------------------------------------------- editar

    /**
     * RF4 + R1: actualiza un encargo. Se compara contra lo que está GUARDADO en la BD
     * (no contra lo que dice la pantalla), así la regla no se puede saltar.
     */
    public void actualizar(EncargoCeramica editado) throws PersistenciaException, ReglaNegocioException {
        EncargoCeramica guardado = buscarExistente(editado.getCodigo());

        if (!guardado.esModificable()) {
            throw new ReglaNegocioException("El encargo " + guardado.getCodigo()
                    + " está Cerrado: no puede editarse (regla R1).");
        }
        if (!guardado.getEstado().puedeCambiarA(editado.getEstado())) {
            throw new ReglaNegocioException("El estado solo puede pasar de \"" + guardado.getEstado()
                    + "\" a \"" + guardado.getEstado().siguiente() + "\" (regla R1).");
        }
        if (!guardado.getTipo().equals(editado.getTipo())) {
            throw new ReglaNegocioException("No se puede cambiar el tipo de un encargo ya registrado.");
        }
        encargoDAO.actualizar(editado);
    }

    /** R1: avanza el encargo exactamente un estado. */
    public EncargoCeramica avanzarEstado(String codigo)
            throws PersistenciaException, ReglaNegocioException {
        EncargoCeramica encargo = buscarExistente(codigo);
        try {
            encargo.avanzarEstado();
        } catch (ValidacionException e) {
            throw new ReglaNegocioException(e.getMessage());
        }
        encargoDAO.actualizar(encargo);
        return encargo;
    }

    // ------------------------------------------------------------ eliminar

    /** RF5 + R1: un encargo Cerrado no puede eliminarse. */
    public void eliminar(String codigo) throws PersistenciaException, ReglaNegocioException {
        EncargoCeramica guardado = buscarExistente(codigo);
        if (!guardado.esModificable()) {
            throw new ReglaNegocioException("El encargo " + codigo
                    + " está Cerrado: no puede eliminarse (regla R1).");
        }
        encargoDAO.eliminar(codigo);
    }

    // ------------------------------------------------------------ apoyo

    private EncargoCeramica buscarExistente(String codigo)
            throws PersistenciaException, ReglaNegocioException {
        return encargoDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ReglaNegocioException("El encargo " + codigo + " ya no existe."));
    }
}
