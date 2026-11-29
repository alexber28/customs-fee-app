package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Вывозная таможенная пошлина (код 2030, процедура Экспорт).
 */
public class ExportDutyPayment extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;
    public static final String CODE = "2030";
    public static final String DEFAULT_NAME = "Вывозная таможенная пошлина";

    private BigDecimal exportPercent;

    public ExportDutyPayment() {
        super();
        setPaymentTypeCode(CODE);
        setPaymentName(DEFAULT_NAME);
        this.exportPercent = BigDecimal.ZERO;
    }

    public ExportDutyPayment(Integer declarationId, Integer itemNumber,
                             BigDecimal customsValueByn, BigDecimal exportPercent) {
        super(declarationId, itemNumber, CODE, DEFAULT_NAME, customsValueByn);
        this.exportPercent = exportPercent != null ? exportPercent : BigDecimal.ZERO;
        calculateAndApply();
    }

    @Override
    public BigDecimal calculateAmount() {
        return roundByn(getTaxBase()
                .multiply(exportPercent)
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
    }

    @Override
    public String buildRateDescription() {
        return roundByn(exportPercent) + " %";
    }

    public BigDecimal getExportPercent() { return exportPercent; }
    public void setExportPercent(BigDecimal exportPercent) { this.exportPercent = exportPercent; }
}