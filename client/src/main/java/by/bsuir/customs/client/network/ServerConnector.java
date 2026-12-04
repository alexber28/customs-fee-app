package by.bsuir.customs.client.network;

import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Request;
import by.bsuir.customs.common.protocol.Response;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Properties;

/**
 * Сетевой клиент для обмена сериализованными командами Request/Response с TCP-сервером.
 */
public final class ServerConnector {
    private static final ServerConnector INSTANCE = new ServerConnector();

    private String host = "localhost";
    private int port = 9090;

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String sessionToken;

    private ServerConnector() {
        loadDefaults();
    }

    public static ServerConnector getInstance() {
        return INSTANCE;
    }

    private void loadDefaults() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("client.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);
                this.host = props.getProperty("server.host", "localhost").trim();
                this.port = Integer.parseInt(props.getProperty("server.port", "9090").trim());
            }
        } catch (Exception ignored) {
        }
    }

    public synchronized void connect(String host, int port) throws IOException {
        disconnect();
        this.host = host.trim();
        this.port = port;
        this.socket = new Socket();
        this.socket.connect(new InetSocketAddress(this.host, this.port), 4000);
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        this.in = new ObjectInputStream(socket.getInputStream());
    }

    public synchronized void ensureConnected() throws IOException {
        if (socket == null || socket.isClosed() || !socket.isConnected()) {
            connect(this.host, this.port);
        }
    }

    public synchronized Response send(CommandType commandType, Serializable payload) {
        try {
            ensureConnected();
            Request request = new Request(commandType, sessionToken, payload);
            out.reset();
            out.writeObject(request);
            out.flush();

            Object raw = in.readObject();
            if (raw instanceof Response response) {
                return response;
            }
            return Response.error("Получен некорректный ответ от сервера.");
        } catch (IOException e) {
            disconnect();
            return Response.error("Потеряно соединение с сервером (" + host + ":" + port + "): " + e.getMessage());
        } catch (ClassNotFoundException e) {
            return Response.error("Ошибка десериализации ответа: " + e.getMessage());
        }
    }

    public synchronized void disconnect() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        } finally {
            socket = null;
            out = null;
            in = null;
        }
    }

    public String getHost() { return host; }
    public int getPort() { return port; }

    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }
}