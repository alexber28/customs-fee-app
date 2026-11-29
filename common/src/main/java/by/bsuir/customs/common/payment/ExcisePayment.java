package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * Акциз при ввозе подакцизных товаров (код 4010).
 */
public class ExcisePayment extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;
    public static final String CODE = "4010";
    public static final String DEFAULT_NAME = "Акциз на ввозимые товары";

    private BigDecimal exciseRateByn;
    private String unitName;

    public ExcisePayment() {
        super();
        setPaymentTypeCode(CODE);
        setPaymentName(DEFAULT_NAME);
        this.exciseRateByn = BigDecimal.ZERO;
        this.unitName = "ЕД";
    }

    public ExcisePayment(Integer declarationId, Integer itemNumber,
                         BigDecimal quantity, BigDecimal exciseRateByn, String unitName) {
        super(declarationId, itemNumber, CODE, DEFAULT_NAME, quantity);
        this.exciseRateByn = exciseRateByn != null ? exciseRateByn : BigDecimal.ZERO;
        this.unitName = unitName != null ? unitName : "ЕД";
        calculateAndApply();
    }

    @Override
    public BigDecimal calculateAmount() {
        return roundByn(getTaxBase().multiply(exciseRateByn));
    }

    @Override
    public String buildRateDescription() {
        return roundByn(exciseRateByn) + " BYN/" + unitName;
    }

    public BigDecimal getExciseRateByn() { return exciseRateByn; }
    public void setExciseRateByn(BigDecimal exciseRateByn) { this.exciseRateByn = exciseRateByn; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }
}