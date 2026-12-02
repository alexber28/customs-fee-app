package by.bsuir.customs.server;

import by.bsuir.customs.server.config.ServerConfig;
import by.bsuir.customs.server.db.DatabaseManager;
import by.bsuir.customs.server.network.CustomsTcpServer;

public class ServerMain {

    public static void main(String[] args) {
        ServerConfig config = ServerConfig.getInstance();
        config.applyCommandLineArgs(args);

        System.out.println("[INIT] Проверка соединения с СУБД PostgreSQL: " + config.getDbUrl());
        try {
            DatabaseManager.getInstance().verifyConnectivity();
            System.out.println("[INIT] Соединение с базой данных customs_db установлено успешно.");
        } catch (Exception e) {
            System.err.println("[FATAL] Не удалось подключиться к PostgreSQL: " + e.getMessage());
            System.err.println("Проверьте, что PostgreSQL запущен, база customs_db создана и пароль в server.properties верный.");
            System.exit(1);
        }

        CustomsTcpServer server = new CustomsTcpServer(config.getServerPort(), config.getThreadPoolSize());
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));

        try {
            server.start();
        } catch (Exception e) {
            System.err.println("[FATAL] Ошибка работы TCP-сервера: " + e.getMessage());
            System.exit(2);
        }
    }
}