package by.bsuir.customs.common.model;

import by.bsuir.customs.common.enums.FeeUnitType;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CustomsFeeRate implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String feeCode;
    private String paymentTypeCode;
    private String description;
    private BigDecimal rateByn;
    private FeeUnitType unitType;
    private LocalDateTime updatedAt;

    public CustomsFeeRate() {
    }

    public CustomsFeeRate(Integer id, String feeCode, String paymentTypeCode,
                          String description, BigDecimal rateByn, FeeUnitType unitType) {
        this.id = id;
        this.feeCode = feeCode;
        this.paymentTypeCode = paymentTypeCode;
        this.description = description;
        this.rateByn = rateByn;
        this.unitType = unitType;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getFeeCode() { return feeCode; }
    public void setFeeCode(String feeCode) { this.feeCode = feeCode; }

    public String getPaymentTypeCode() { return paymentTypeCode; }
    public void setPaymentTypeCode(String paymentTypeCode) { this.paymentTypeCode = paymentTypeCode; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getRateByn() { return rateByn; }
    public void setRateByn(BigDecimal rateByn) { this.rateByn = rateByn; }

    public FeeUnitType getUnitType() { return unitType; }
    public void setUnitType(FeeUnitType unitType) { this.unitType = unitType; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return description + " (" + rateByn + " BYN)";
    }
}