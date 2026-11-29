package by.bsuir.customs.common.enums;

public enum DutyRateType {
    AD_VALOREM("Адвалорная (%)"),
    SPECIFIC("Специфическая (EUR/кг)"),
    COMBINED("Комбинированная (%, но не менее EUR/кг)");

    private final String displayName;

    DutyRateType(String displayName) {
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