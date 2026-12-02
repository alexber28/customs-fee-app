package by.bsuir.customs.server.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ServerConfig {
    private static volatile ServerConfig instance;
    private final Properties properties = new Properties();

    private ServerConfig() {
        loadDefaultsFromClasspath();
        loadExternalFileIfPresent();
    }

    public static ServerConfig getInstance() {
        if (instance == null) {
            synchronized (ServerConfig.class) {
                if (instance == null) {
                    instance = new ServerConfig();
                }
            }
        }
        return instance;
    }

    private void loadDefaultsFromClasspath() {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("server.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            System.err.println("Предупреждение: не удалось прочитать встроенный server.properties: " + e.getMessage());
        }
    }

    private void loadExternalFileIfPresent() {
        Path externalPath = Path.of("server.properties");
        if (Files.exists(externalPath)) {
            try (InputStream in = new FileInputStream(externalPath.toFile())) {
                properties.load(in);
                System.out.println("Загружена внешняя конфигурация из " + externalPath.toAbsolutePath());
            } catch (IOException e) {
                System.err.println("Ошибка чтения внешнего server.properties: " + e.getMessage());
            }
        }
    }

    /**
     * Переопределение параметров через аргументы командной строки формата --key=value.
     */
    public void applyCommandLineArgs(String[] args) {
        if (args == null) return;
        for (String arg : args) {
            if (arg.startsWith("--") && arg.contains("=")) {
                String[] parts = arg.substring(2).split("=", 2);
                properties.setProperty(parts[0].trim(), parts[1].trim());
            }
        }
    }

    public int getServerPort() {
        return Integer.parseInt(properties.getProperty("server.port", "9090"));
    }

    public int getThreadPoolSize() {
        return Integer.parseInt(properties.getProperty("server.thread.pool.size", "16"));
    }

    public String getDbUrl() {
        return properties.getProperty("db.url", "jdbc:postgresql://localhost:5432/customs_db");
    }

    public String getDbUser() {
        return properties.getProperty("db.user", "postgres");
    }

    public String getDbPassword() {
        return properties.getProperty("db.password", "postgres");
    }
}