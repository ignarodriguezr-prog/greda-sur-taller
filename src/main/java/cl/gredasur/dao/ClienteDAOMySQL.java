package cl.gredasur.dao;

import cl.gredasur.model.Cliente;
import cl.gredasur.model.ValidacionException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación concreta de IClienteDAO para MySQL. Todas las sentencias son parametrizadas (?). */
public class ClienteDAOMySQL implements IClienteDAO {

    private static final String SQL_LISTAR = "SELECT codigo, nombre FROM cliente ORDER BY nombre";
    private static final String SQL_BUSCAR = "SELECT codigo, nombre FROM cliente WHERE codigo = ?";
    private static final String SQL_INSERTAR = "INSERT INTO cliente (codigo, nombre) VALUES (?, ?)";

    @Override
    public List<Cliente> listar() throws PersistenciaException {
        List<Cliente> clientes = new ArrayList<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                clientes.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo listar los clientes: " + e.getMessage(), e);
        }
        return clientes;
    }

    @Override
    public Optional<Cliente> buscarPorCodigo(String codigo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo buscar el cliente: " + e.getMessage(), e);
        }
    }

    @Override
    public void insertar(Cliente cliente) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setString(1, cliente.getCodigo());
            ps.setString(2, cliente.getNombre());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar el cliente: " + e.getMessage(), e);
        }
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        try {
            return new Cliente(rs.getString("codigo"), rs.getString("nombre"));
        } catch (ValidacionException e) {
            throw new SQLException("Dato inválido en la BD: " + e.getMessage(), e);
        }
    }
}
