package cl.gredasur.dao;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Configura y entrega conexiones a MySQL (IL 3.2).
 * Los parámetros se leen una sola vez desde db.properties.
 * El driver mysql-connector-j (pom.xml) es el que traduce las llamadas JDBC al protocolo de MySQL.
 */
public final class ConexionBD {

    private static final Properties CONFIG = cargarConfiguracion();

    private ConexionBD() {
    }

    private static Properties cargarConfiguracion() {
        Properties props = new Properties();
        try (InputStream entrada = ConexionBD.class.getResourceAsStream("/db.properties")) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontró db.properties en resources.");
            }
            props.load(entrada);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer db.properties.", e);
        }
        return props;
    }

    /**
     * Abre una conexión nueva. Quien la usa debe cerrarla (try-with-resources),
     * así nunca quedan conexiones abiertas.
     */
    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(
                CONFIG.getProperty("db.url"),
                CONFIG.getProperty("db.usuario"),
                CONFIG.getProperty("db.clave"));
    }
}
