package cl.duoc.contactsfx.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Entrega conexiones JDBC a la base de datos MySQL/MariaDB de la aplicación.
 * <p>
 * No mantiene un pool: cada llamada a {@link #getConnection()} abre una conexión nueva.
 * Quien la pide debe cerrarla, idealmente con un bloque try-with-resources.
 */
public class DbConnection {
    /** URL JDBC de la base de datos {@code contactsfx} en el servidor local. */
    private static final String URL = "jdbc:mysql://localhost:3306/contactsfx";
    /** Usuario de la base de datos. */
    private static final String USER = "root";
    /** Contraseña del usuario; {@code null} indica que no tiene contraseña. */
    private static final String PASSWORD = null;

    /**
     * Constructor privado: es una clase de utilidad y no debe instanciarse.
     */
    private DbConnection() {
    }

    /**
     * Abre una nueva conexión a la base de datos.
     *
     * @return Conexión abierta. Quien la recibe debe cerrarla.
     * @throws SQLException Si el servidor no está disponible o las credenciales son incorrectas.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
