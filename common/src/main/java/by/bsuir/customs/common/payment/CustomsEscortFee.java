package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * Таможенный сбор за таможенное сопровождение товаров (код 1020, процедура Транзит).
 */
public class CustomsEscortFee extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;
    public static final String CODE = "1020";
    public static final String DEFAULT_NAME = "Таможенный сбор за таможенное сопровождение товаров";

    private BigDecimal hourlyRateByn;
    private int escortHours;

    public CustomsEscortFee() {
        super();
        setPaymentTypeCode(CODE);
        setPaymentName(DEFAULT_NAME);
        this.hourlyRateByn = BigDecimal.ZERO;
    }

    public CustomsEscortFee(Integer declarationId, BigDecimal hourlyRateByn, int escortHours) {
        super(declarationId, null, CODE, DEFAULT_NAME, BigDecimal.valueOf(escortHours));
        this.hourlyRateByn = roundByn(hourlyRateByn);
        this.escortHours = Math.max(0, escortHours);
        calculateAndApply();
    }

    @Override
    public BigDecimal calculateAmount() {
        return roundByn(hourlyRateByn.multiply(BigDecimal.valueOf(escortHours)));
    }

    @Override
    public String buildRateDescription() {
        return roundByn(hourlyRateByn) + " BYN/ч (" + escortHours + " ч)";
    }

    public BigDecimal getHourlyRateByn() { return hourlyRateByn; }
    public void setHourlyRateByn(BigDecimal hourlyRateByn) { this.hourlyRateByn = roundByn(hourlyRateByn); }

    public int getEscortHours() { return escortHours; }
    public void setEscortHours(int escortHours) { this.escortHours = escortHours; }
}