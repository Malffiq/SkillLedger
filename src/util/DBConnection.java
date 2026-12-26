package util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC database connections using externalized configuration from
 * {@code config/db.properties}, falling back to local defaults when absent.
 */
public class DBConnection {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/skillledger_db";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "root";

    private static final Properties PROPERTIES = loadProperties();

    private DBConnection() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path configPath = Paths.get("config", "db.properties");
        if (Files.exists(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                props.load(in);
            } catch (IOException ignored) {
                // Fall back to default local credentials if properties file cannot be read.
            }
        }
        return props;
    }

    public static Connection getConnection() throws SQLException {
        String url = PROPERTIES.getProperty("db.url", DEFAULT_URL);
        String user = PROPERTIES.getProperty("db.user", DEFAULT_USER);
        String password = PROPERTIES.getProperty("db.password", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }
}
