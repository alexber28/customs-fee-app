package by.bsuir.customs.common.protocol;

import java.io.Serial;
import java.io.Serializable;

public class Request implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private CommandType commandType;
    private String sessionToken;
    private Serializable payload;

    public Request() {
    }

    public Request(CommandType commandType, Serializable payload) {
        this.commandType = commandType;
        this.payload = payload;
    }

    public Request(CommandType commandType, String sessionToken, Serializable payload) {
        this.commandType = commandType;
        this.sessionToken = sessionToken;
        this.payload = payload;
    }

    public CommandType getCommandType() { return commandType; }
    public void setCommandType(CommandType commandType) { this.commandType = commandType; }

    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }

    public Serializable getPayload() { return payload; }
    public void setPayload(Serializable payload) { this.payload = payload; }

    @SuppressWarnings("unchecked")
    public <T> T getPayloadAs(Class<T> type) {
        return (T) payload;
    }
}