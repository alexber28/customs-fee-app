package by.bsuir.customs.common.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Исключение форматно-логического контроля (ФЛК) декларации со списком нарушений по графам ДТ.
 */
public class ValidationException extends CustomsSystemException {
    private final List<String> violations;

    public ValidationException(String singleViolation) {
        super(singleViolation);
        this.violations = List.of(singleViolation);
    }

    public ValidationException(List<String> violations) {
        super("Форматно-логический контроль не пройден (" + violations.size() + " ошибок)");
        this.violations = new ArrayList<>(violations);
    }

    public List<String> getViolations() {
        return Collections.unmodifiableList(violations);
    }
}