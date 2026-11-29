package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * Таможенный сбор за совершение таможенных операций (код 1010).
 * Определяется по наибольшей фиксированной ставке в BYN среди групп ТН ВЭД товаров партии.
 */
public class CustomsOperationFee extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;
    public static final String CODE = "1010";
    public static final String DEFAULT_NAME = "Таможенный сбор за совершение таможенных операций";

    private BigDecimal fixedRateByn;

    public CustomsOperationFee() {
        super();
        setPaymentTypeCode(CODE);
        setPaymentName(DEFAULT_NAME);
        this.fixedRateByn = BigDecimal.ZERO;
    }

    public CustomsOperationFee(Integer declarationId, BigDecimal totalCustomsValueByn, BigDecimal fixedRateByn) {
        super(declarationId, null, CODE, DEFAULT_NAME, totalCustomsValueByn);
        this.fixedRateByn = roundByn(fixedRateByn);
        calculateAndApply();
    }

    @Override
    public BigDecimal calculateAmount() {
        return roundByn(fixedRateByn);
    }

    @Override
    public String buildRateDescription() {
        return roundByn(fixedRateByn) + " BYN";
    }

    public BigDecimal getFixedRateByn() { return fixedRateByn; }
    public void setFixedRateByn(BigDecimal fixedRateByn) { this.fixedRateByn = roundByn(fixedRateByn); }
}