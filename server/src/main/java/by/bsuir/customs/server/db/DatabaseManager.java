package by.bsuir.customs.server.db;

import by.bsuir.customs.server.config.ServerConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Менеджер JDBC-подключений к СУБД PostgreSQL (паттерн Singleton).
 */
public final class DatabaseManager {
    private static volatile DatabaseManager instance;

    private DatabaseManager() {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("JDBC-драйвер PostgreSQL не найден в classpath", e);
        }
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseManager.class) {
                if (instance == null) {
                    instance = new DatabaseManager();
                }
            }
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        ServerConfig config = ServerConfig.getInstance();
        return DriverManager.getConnection(
                config.getDbUrl(),
                config.getDbUser(),
                config.getDbPassword()
        );
    }

    public void verifyConnectivity() throws SQLException {
        try (Connection conn = getConnection()) {
            if (!conn.isValid(3)) {
                throw new SQLException("Проверка соединения с PostgreSQL завершилась неудачно");
            }
        }
    }
}