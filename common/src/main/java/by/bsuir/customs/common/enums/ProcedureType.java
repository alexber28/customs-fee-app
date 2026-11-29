package by.bsuir.customs.common.enums;

public enum ProcedureType {
    IM40("ИМ 40", "Выпуск для внутреннего потребления (Импорт)"),
    EK10("ЭК 10", "Экспорт"),
    TR80("ТР 80", "Таможенный транзит");

    private final String shortCode;
    private final String fullName;

    ProcedureType(String shortCode, String fullName) {
        this.shortCode = shortCode;
        this.fullName = fullName;
    }

    public String getShortCode() {
        return shortCode;
    }

    public String getFullName() {
        return fullName;
    }

    @Override
    public String toString() {
        return shortCode + " — " + fullName;
    }
}