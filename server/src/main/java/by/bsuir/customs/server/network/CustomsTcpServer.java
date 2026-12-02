package by.bsuir.customs.server.network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Многопоточный TCP-сервер на базе пула потоков ExecutorService.
 */
public class CustomsTcpServer {

    private final int port;
    private final ExecutorService clientPool;
    private final CommandDispatcher dispatcher;
    private volatile boolean running;
    private ServerSocket serverSocket;

    public CustomsTcpServer(int port, int threadPoolSize) {
        this.port = port;
        this.clientPool = Executors.newFixedThreadPool(threadPoolSize);
        this.dispatcher = new CommandDispatcher();
    }

    public void start() throws IOException {
        running = true;
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            System.out.println("==================================================================");
            System.out.println(" Сервер АИС «Таможенные сборы и декларирование» успешно запущен!");
            System.out.println(" Прослушиваемый TCP-порт: " + port);
            System.out.println(" Ожидание подключений клиентских рабочих мест...");
            System.out.println("==================================================================");

            while (running) {
                try {
                    Socket clientSocket = ss.accept();
                    clientPool.submit(new ClientHandler(clientSocket, dispatcher));
                } catch (IOException acceptEx) {
                    if (running) {
                        System.err.println("Ошибка при принятии соединения: " + acceptEx.getMessage());
                    }
                }
            }
        } finally {
            stop();
        }
    }

    public void stop() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        clientPool.shutdownNow();
        System.out.println("[SERVER] Многопоточный сервер остановлен.");
    }
}