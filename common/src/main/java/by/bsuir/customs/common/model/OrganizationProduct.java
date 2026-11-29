package by.bsuir.customs.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

public class OrganizationProduct implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String skuArticle;
    private String commercialName;
    private String tnvedCode;
    private String originCountryCode;
    private String unitName = "ШТ";
    private BigDecimal defaultGrossWeightKg;
    private BigDecimal defaultNetWeightKg;
    private BigDecimal defaultUnitPrice;
    private String defaultCurrencyCode;

    public OrganizationProduct() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getSkuArticle() { return skuArticle; }
    public void setSkuArticle(String skuArticle) { this.skuArticle = skuArticle; }

    public String getCommercialName() { return commercialName; }
    public void setCommercialName(String commercialName) { this.commercialName = commercialName; }

    public String getTnvedCode() { return tnvedCode; }
    public void setTnvedCode(String tnvedCode) { this.tnvedCode = tnvedCode; }

    public String getOriginCountryCode() { return originCountryCode; }
    public void setOriginCountryCode(String originCountryCode) { this.originCountryCode = originCountryCode; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public BigDecimal getDefaultGrossWeightKg() { return defaultGrossWeightKg; }
    public void setDefaultGrossWeightKg(BigDecimal defaultGrossWeightKg) { this.defaultGrossWeightKg = defaultGrossWeightKg; }

    public BigDecimal getDefaultNetWeightKg() { return defaultNetWeightKg; }
    public void setDefaultNetWeightKg(BigDecimal defaultNetWeightKg) { this.defaultNetWeightKg = defaultNetWeightKg; }

    public BigDecimal getDefaultUnitPrice() { return defaultUnitPrice; }
    public void setDefaultUnitPrice(BigDecimal defaultUnitPrice) { this.defaultUnitPrice = defaultUnitPrice; }

    public String getDefaultCurrencyCode() { return defaultCurrencyCode; }
    public void setDefaultCurrencyCode(String defaultCurrencyCode) { this.defaultCurrencyCode = defaultCurrencyCode; }

    @Override
    public String toString() {
        return skuArticle + " — " + commercialName + " (" + tnvedCode + ")";
    }
}