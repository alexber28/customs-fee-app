package by.bsuir.customs.common.payment;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Абстрактный базовый класс иерархии таможенных сборов и платежей (Графа 47 / Графа B ДТ).
 */
public abstract class AbstractCustomsPayment implements Serializable, Comparable<AbstractCustomsPayment> {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer id;
    private Integer declarationId;
    private Integer itemNumber; // null для общедекларационных сборов (1010, 1020)
    private String paymentTypeCode;
    private String paymentName;
    private BigDecimal taxBase;
    private String rateDescription;
    private BigDecimal amountByn;

    protected AbstractCustomsPayment() {
        this.taxBase = BigDecimal.ZERO;
        this.amountByn = BigDecimal.ZERO;
    }

    protected AbstractCustomsPayment(Integer declarationId, Integer itemNumber,
                                     String paymentTypeCode, String paymentName, BigDecimal taxBase) {
        this.declarationId = declarationId;
        this.itemNumber = itemNumber;
        this.paymentTypeCode = paymentTypeCode;
        this.paymentName = paymentName;
        this.taxBase = taxBase != null ? roundByn(taxBase) : BigDecimal.ZERO;
        this.amountByn = BigDecimal.ZERO;
    }

    /**
     * Полиморфный расчёт величины таможенного платежа в белорусских рублях (BYN).
     */
    public abstract BigDecimal calculateAmount();

    /**
     * Формирование строкового представления применённой ставки для Графы 47 ДТ.
     */
    public abstract String buildRateDescription();

    /**
     * Вычисление и фиксация результата внутри объекта.
     */
    public void calculateAndApply() {
        this.rateDescription = buildRateDescription();
        this.amountByn = roundByn(calculateAmount());
    }

    /**
     * Перегруженный метод расчёта с одновременным обновлением налоговой базы (основы начисления).
     */
    public void calculateAndApply(BigDecimal updatedTaxBase) {
        this.taxBase = roundByn(updatedTaxBase);
        calculateAndApply();
    }

    /**
     * Статический служебный метод банковского округления сумм в BYN до копеек (2 знака).
     */
    public static BigDecimal roundByn(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public int compareTo(AbstractCustomsPayment other) {
        if (other == null) {
            return 1;
        }
        int codeCompare = Objects.compare(this.paymentTypeCode, other.paymentTypeCode, String::compareTo);
        if (codeCompare != 0) {
            return codeCompare;
        }
        if (this.itemNumber == null && other.itemNumber == null) return 0;
        if (this.itemNumber == null) return -1;
        if (other.itemNumber == null) return 1;
        return this.itemNumber.compareTo(other.itemNumber);
    }

    // Геттеры и сеттеры (инкапсуляция)
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getDeclarationId() { return declarationId; }
    public void setDeclarationId(Integer declarationId) { this.declarationId = declarationId; }

    public Integer getItemNumber() { return itemNumber; }
    public void setItemNumber(Integer itemNumber) { this.itemNumber = itemNumber; }

    public String getPaymentTypeCode() { return paymentTypeCode; }
    public void setPaymentTypeCode(String paymentTypeCode) { this.paymentTypeCode = paymentTypeCode; }

    public String getPaymentName() { return paymentName; }
    public void setPaymentName(String paymentName) { this.paymentName = paymentName; }

    public BigDecimal getTaxBase() { return taxBase; }
    public void setTaxBase(BigDecimal taxBase) { this.taxBase = roundByn(taxBase); }

    public String getRateDescription() { return rateDescription; }
    public void setRateDescription(String rateDescription) { this.rateDescription = rateDescription; }

    public BigDecimal getAmountByn() { return amountByn; }
    public void setAmountByn(BigDecimal amountByn) { this.amountByn = roundByn(amountByn); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AbstractCustomsPayment that)) return false;
        return Objects.equals(id, that.id)
                && Objects.equals(declarationId, that.declarationId)
                && Objects.equals(itemNumber, that.itemNumber)
                && Objects.equals(paymentTypeCode, that.paymentTypeCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, declarationId, itemNumber, paymentTypeCode);
    }
}