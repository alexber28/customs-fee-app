package by.bsuir.customs.common.exception;

public class CustomsSystemException extends Exception {
    public CustomsSystemException(String message) {
        super(message);
    }

    public CustomsSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}