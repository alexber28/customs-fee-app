package by.bsuir.customs.common.exception;

public class CustomsCalculationException extends CustomsSystemException {
    public CustomsCalculationException(String message) {
        super(message);
    }

    public CustomsCalculationException(String message, Throwable cause) {
        super(message, cause);
    }
}