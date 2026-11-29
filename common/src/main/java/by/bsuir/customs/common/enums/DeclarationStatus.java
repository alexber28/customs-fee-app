package by.bsuir.customs.common.enums;

public enum DeclarationStatus {
    DRAFT("Черновик"),
    SUBMITTED("Подана на контроль"),
    RETURNED("Возвращена на доработку"),
    KT_ADJUSTED("Проведена КТС"),
    RELEASED("Выпуск разрешён"),
    REJECTED("Отказано в выпуске");

    private final String displayName;

    DeclarationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isEditableByDeclarant() {
        return this == DRAFT || this == RETURNED;
    }

    @Override
    public String toString() {
        return displayName;
    }
}