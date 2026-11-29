package by.bsuir.customs.common.enums;

public enum Role {
    DECLARANT("Декларант"),
    INSPECTOR("Таможенный инспектор"),
    ADMIN("Администратор системы");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}