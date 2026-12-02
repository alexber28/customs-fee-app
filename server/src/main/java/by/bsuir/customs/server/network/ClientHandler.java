package by.bsuir.customs.server.network;

import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Request;
import by.bsuir.customs.common.protocol.Response;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;

/**
 * Поток обслуживания отдельного подключённого TCP-клиента.
 */
public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final CommandDispatcher dispatcher;

    public ClientHandler(Socket clientSocket, CommandDispatcher dispatcher) {
        this.clientSocket = clientSocket;
        this.dispatcher = dispatcher;
    }

    @Override
    public void run() {
        String remoteAddress = clientSocket.getRemoteSocketAddress().toString();
        System.out.println("[TCP] Подключён клиент: " + remoteAddress);
        String lastSessionToken = null;

        try (Socket socket = this.clientSocket;
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

            out.flush(); // Обязательно отправляем заголовок сериализации до создания ObjectInputStream на клиенте

            while (!Thread.currentThread().isInterrupted() && !socket.isClosed()) {
                Object raw = in.readObject();
                if (!(raw instanceof Request request)) {
                    out.writeObject(Response.error("Неизвестный формат сетевого пакета."));
                    out.flush();
                    continue;
                }

                if (request.getSessionToken() != null) {
                    lastSessionToken = request.getSessionToken();
                }

                System.out.printf("[CMD] %s -> %s%n", remoteAddress, request.getCommandType());
                Response response = dispatcher.dispatch(request);

                out.reset(); // Очищаем кэш сериализации, чтобы всегда уходили свежие версии объектов
                out.writeObject(response);
                out.flush();

                if (request.getCommandType() == CommandType.LOGOUT) {
                    lastSessionToken = null;
                }
            }
        } catch (EOFException | SocketException e) {
            System.out.println("[TCP] Клиент отключился: " + remoteAddress);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[TCP ERROR] Ошибка обмена с клиентом " + remoteAddress + ": " + e.getMessage());
        } finally {
            if (lastSessionToken != null) {
                SessionManager.getInstance().invalidateSession(lastSessionToken);
            }
        }
    }
}