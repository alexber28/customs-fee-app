package by.bsuir.customs.common.enums;

public enum FeeUnitType {
    PER_DECLARATION("За декларацию"),
    PER_HOUR("За 1 час сопровождения");

    private final String displayName;

    FeeUnitType(String displayName) {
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