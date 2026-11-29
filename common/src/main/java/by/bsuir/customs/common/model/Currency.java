package by.bsuir.customs.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Currency implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String code;
    private String numericCode;
    private String name;
    private int scale = 1;
    private BigDecimal rateToByn;
    private LocalDateTime updatedAt;

    public Currency() {
    }

    public Currency(String code, String numericCode, String name, int scale, BigDecimal rateToByn) {
        this.code = code;
        this.numericCode = numericCode;
        this.name = name;
        this.scale = scale;
        this.rateToByn = rateToByn;
    }

    /**
     * Эффективный курс за 1 единицу валюты (с учётом масштаба НБ РБ: 100 RUB, 10 CNY и т.д.).
     */
    public BigDecimal getUnitRateToByn() {
        if (rateToByn == null || scale <= 0) {
            return BigDecimal.ONE;
        }
        return rateToByn.divide(BigDecimal.valueOf(scale), 6, RoundingMode.HALF_UP);
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getNumericCode() { return numericCode; }
    public void setNumericCode(String numericCode) { this.numericCode = numericCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getScale() { return scale; }
    public void setScale(int scale) { this.scale = scale; }

    public BigDecimal getRateToByn() { return rateToByn; }
    public void setRateToByn(BigDecimal rateToByn) { this.rateToByn = rateToByn; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return code + " — " + name + " (" + rateToByn + " BYN за " + scale + ")";
    }
}