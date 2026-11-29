package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * Универсальное представление сохранённой записи таможенного платежа из БД.
 */
public class GenericPaymentRecord extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;

    public GenericPaymentRecord() {
        super();
    }

    public GenericPaymentRecord(Integer id, Integer declarationId, Integer itemNumber,
                                String paymentTypeCode, String paymentName,
                                BigDecimal taxBase, String rateDescription, BigDecimal amountByn) {
        super(declarationId, itemNumber, paymentTypeCode, paymentName, taxBase);
        setId(id);
        setRateDescription(rateDescription);
        setAmountByn(amountByn);
    }

    @Override
    public BigDecimal calculateAmount() {
        return getAmountByn();
    }

    @Override
    public String buildRateDescription() {
        return getRateDescription();
    }
}