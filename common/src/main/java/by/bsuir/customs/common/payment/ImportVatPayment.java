package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Налог на добавленную стоимость (код 5010, ст. 99 НК РБ: база = ТС + Пошлина + Акциз).
 */
public class ImportVatPayment extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;
    public static final String CODE = "5010";
    public static final String DEFAULT_NAME = "Налог на добавленную стоимость (НДС)";

    private BigDecimal vatPercent;

    public ImportVatPayment() {
        super();
        setPaymentTypeCode(CODE);
        setPaymentName(DEFAULT_NAME);
        this.vatPercent = BigDecimal.valueOf(20);
    }

    public ImportVatPayment(Integer declarationId, Integer itemNumber,
                            BigDecimal customsValueByn, BigDecimal dutyAmountByn,
                            BigDecimal exciseAmountByn, BigDecimal vatPercent) {
        super(declarationId, itemNumber, CODE, DEFAULT_NAME,
                customsValueByn.add(dutyAmountByn).add(exciseAmountByn));
        this.vatPercent = vatPercent != null ? vatPercent : BigDecimal.ZERO;
        calculateAndApply();
    }

    @Override
    public BigDecimal calculateAmount() {
        return roundByn(getTaxBase()
                .multiply(vatPercent)
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
    }

    @Override
    public String buildRateDescription() {
        return roundByn(vatPercent) + " %";
    }

    public BigDecimal getVatPercent() { return vatPercent; }
    public void setVatPercent(BigDecimal vatPercent) { this.vatPercent = vatPercent; }
}