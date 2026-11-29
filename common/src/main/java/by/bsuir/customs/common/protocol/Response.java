package by.bsuir.customs.common.protocol;

import java.io.Serial;
import java.io.Serializable;

public class Response implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private boolean success;
    private String message;
    private Serializable data;

    public Response() {
    }

    public Response(boolean success, String message, Serializable data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static Response ok(String message, Serializable data) {
        return new Response(true, message, data);
    }

    public static Response ok(Serializable data) {
        return new Response(true, "OK", data);
    }

    public static Response error(String message) {
        return new Response(false, message, null);
    }

    public static Response error(String message, Serializable details) {
        return new Response(false, message, details);
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Serializable getData() { return data; }
    public void setData(Serializable data) { this.data = data; }

    @SuppressWarnings("unchecked")
    public <T> T getDataAs(Class<T> type) {
        return (T) data;
    }
}