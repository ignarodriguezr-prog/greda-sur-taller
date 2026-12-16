package cl.gredasur.dao;

import cl.gredasur.model.Cliente;
import cl.gredasur.model.EncargoCeramica;
import cl.gredasur.model.Escultura;
import cl.gredasur.model.Esmalte;
import cl.gredasur.model.EstadoEncargo;
import cl.gredasur.model.ValidacionException;
import cl.gredasur.model.Vajilla;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación concreta de IEncargoDAO para MySQL (IL 3.3 / 3.4).
 *
 * - Todas las sentencias usan PreparedStatement con "?" (nunca se concatenan valores).
 * - Insertar y actualizar tocan DOS tablas (encargo + vajilla/escultura), por eso usan
 *   una TRANSACCIÓN: o se guardan las dos, o ninguna (commit / rollback).
 */
public class EncargoDAOMySQL implements IEncargoDAO {

    /** Un solo SELECT trae datos comunes, cliente y datos propios de cada tipo. */
    private static final String SQL_SELECT_BASE =
            "SELECT e.codigo, e.descripcion, e.fecha_registro, e.unidades, e.estado, e.tipo, "
            + "       c.codigo AS codigo_cliente, c.nombre AS nombre_cliente, "
            + "       v.piezas_por_unidad, v.esmalte, s.altura_cm, s.complejidad "
            + "FROM encargo e "
            + "JOIN cliente c        ON c.codigo = e.codigo_cliente "
            + "LEFT JOIN vajilla v   ON v.codigo = e.codigo "
            + "LEFT JOIN escultura s ON s.codigo = e.codigo ";

    private static final String SQL_LISTAR = SQL_SELECT_BASE + "ORDER BY e.codigo";
    private static final String SQL_BUSCAR = SQL_SELECT_BASE + "WHERE e.codigo = ?";

    private static final String SQL_INSERTAR_ENCARGO =
            "INSERT INTO encargo (codigo, descripcion, fecha_registro, unidades, estado, tipo, codigo_cliente) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_INSERTAR_VAJILLA =
            "INSERT INTO vajilla (codigo, piezas_por_unidad, esmalte) VALUES (?, ?, ?)";
    private static final String SQL_INSERTAR_ESCULTURA =
            "INSERT INTO escultura (codigo, altura_cm, complejidad) VALUES (?, ?, ?)";

    private static final String SQL_ACTUALIZAR_ENCARGO =
            "UPDATE encargo SET descripcion = ?, fecha_registro = ?, unidades = ?, estado = ?, codigo_cliente = ? "
            + "WHERE codigo = ?";
    private static final String SQL_ACTUALIZAR_VAJILLA =
            "UPDATE vajilla SET piezas_por_unidad = ?, esmalte = ? WHERE codigo = ?";
    private static final String SQL_ACTUALIZAR_ESCULTURA =
            "UPDATE escultura SET altura_cm = ?, complejidad = ? WHERE codigo = ?";

    // ON DELETE CASCADE en vajilla/escultura borra automáticamente la fila del subtipo.
    private static final String SQL_ELIMINAR = "DELETE FROM encargo WHERE codigo = ?";

    private static final String SQL_ULTIMO_CODIGO = "SELECT MAX(codigo) AS ultimo FROM encargo";

    // ------------------------------------------------------------------ READ

    @Override
    public List<EncargoCeramica> listar() throws PersistenciaException {
        List<EncargoCeramica> encargos = new ArrayList<>();
        // Mapa para que todos los encargos de un mismo cliente compartan el MISMO objeto Cliente.
        Map<String, Cliente> clientes = new HashMap<>();
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                encargos.add(mapear(rs, clientes));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo listar los encargos: " + e.getMessage(), e);
        }
        return encargos;
    }

    @Override
    public Optional<EncargoCeramica> buscarPorCodigo(String codigo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapear(rs, new HashMap<>()));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo buscar el encargo: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<String> ultimoCodigo() throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ULTIMO_CODIGO);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return Optional.ofNullable(rs.getString("ultimo"));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo obtener el último código: " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------- CREATE

    @Override
    public void insertar(EncargoCeramica encargo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);                 // inicio de la transacción
            try {
                try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_ENCARGO)) {
                    ps.setString(1, encargo.getCodigo());
                    ps.setString(2, encargo.getDescripcion());
                    ps.setDate(3, Date.valueOf(encargo.getFechaRegistro()));
                    ps.setInt(4, encargo.getUnidades());
                    ps.setString(5, encargo.getEstado().name());
                    ps.setString(6, encargo.getTipo());
                    ps.setString(7, encargo.getCliente().getCodigo());
                    ps.executeUpdate();
                }
                insertarDatosPropios(con, encargo);
                con.commit();                         // todo OK: se confirma
            } catch (SQLException e) {
                con.rollback();                       // algo falló: se deshace todo
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar el encargo: " + e.getMessage(), e);
        }
    }

    /** Polimorfismo: según el subtipo REAL del objeto, se inserta en una u otra tabla. */
    private void insertarDatosPropios(Connection con, EncargoCeramica encargo) throws SQLException {
        if (encargo instanceof Vajilla) {
            Vajilla v = (Vajilla) encargo;
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_VAJILLA)) {
                ps.setString(1, v.getCodigo());
                ps.setInt(2, v.getPiezasPorUnidad());
                ps.setString(3, v.getEsmalte().name());
                ps.executeUpdate();
            }
        } else if (encargo instanceof Escultura) {
            Escultura s = (Escultura) encargo;
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_ESCULTURA)) {
                ps.setString(1, s.getCodigo());
                ps.setInt(2, s.getAlturaCm());
                ps.setInt(3, s.getComplejidad());
                ps.executeUpdate();
            }
        } else {
            throw new SQLException("Tipo de encargo no soportado: " + encargo.getTipo());
        }
    }

    // ---------------------------------------------------------------- UPDATE

    @Override
    public void actualizar(EncargoCeramica encargo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_ENCARGO)) {
                    ps.setString(1, encargo.getDescripcion());
                    ps.setDate(2, Date.valueOf(encargo.getFechaRegistro()));
                    ps.setInt(3, encargo.getUnidades());
                    ps.setString(4, encargo.getEstado().name());
                    ps.setString(5, encargo.getCliente().getCodigo());
                    ps.setString(6, encargo.getCodigo());   // WHERE: el código no se modifica
                    ps.executeUpdate();
                }
                actualizarDatosPropios(con, encargo);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar el encargo: " + e.getMessage(), e);
        }
    }

    private void actualizarDatosPropios(Connection con, EncargoCeramica encargo) throws SQLException {
        if (encargo instanceof Vajilla) {
            Vajilla v = (Vajilla) encargo;
            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_VAJILLA)) {
                ps.setInt(1, v.getPiezasPorUnidad());
                ps.setString(2, v.getEsmalte().name());
                ps.setString(3, v.getCodigo());
                ps.executeUpdate();
            }
        } else if (encargo instanceof Escultura) {
            Escultura s = (Escultura) encargo;
            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_ESCULTURA)) {
                ps.setInt(1, s.getAlturaCm());
                ps.setInt(2, s.getComplejidad());
                ps.setString(3, s.getCodigo());
                ps.executeUpdate();
            }
        }
    }

    // ---------------------------------------------------------------- DELETE

    @Override
    public void eliminar(String codigo) throws PersistenciaException {
        try (Connection con = ConexionBD.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setString(1, codigo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar el encargo: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------- ResultSet → objeto

    /** Convierte una fila del SELECT en Vajilla o Escultura según la columna "tipo". */
    private EncargoCeramica mapear(ResultSet rs, Map<String, Cliente> clientes) throws SQLException {
        try {
            String codigoCliente = rs.getString("codigo_cliente");
            Cliente cliente = clientes.get(codigoCliente);
            if (cliente == null) {
                cliente = new Cliente(codigoCliente, rs.getString("nombre_cliente"));
                clientes.put(codigoCliente, cliente);
            }

            String codigo = rs.getString("codigo");
            String descripcion = rs.getString("descripcion");
            LocalDate fecha = rs.getDate("fecha_registro").toLocalDate();
            int unidades = rs.getInt("unidades");
            EstadoEncargo estado = EstadoEncargo.desdeBD(rs.getString("estado"));
            String tipo = rs.getString("tipo");

            if (Vajilla.TIPO.equals(tipo)) {
                return new Vajilla(codigo, descripcion, fecha, unidades, estado, cliente,
                        rs.getInt("piezas_por_unidad"), Esmalte.valueOf(rs.getString("esmalte")));
            } else if (Escultura.TIPO.equals(tipo)) {
                return new Escultura(codigo, descripcion, fecha, unidades, estado, cliente,
                        rs.getInt("altura_cm"), rs.getInt("complejidad"));
            }
            throw new SQLException("Tipo desconocido en la BD: " + tipo);
        } catch (ValidacionException e) {
            throw new SQLException("Dato inválido en la BD: " + e.getMessage(), e);
        }
    }
}
