package by.bsuir.customs.common.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

public class DeclarationItem implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer declarationId;
    private int itemNumber;
    private Integer productId;
    private String tnvedCode;
    private String description;
    private String originCountryCode;
    private BigDecimal quantity = BigDecimal.ONE;
    private String unitName = "ШТ";
    private BigDecimal grossWeightKg = BigDecimal.ZERO;
    private BigDecimal netWeightKg = BigDecimal.ZERO;
    private BigDecimal invoiceValueCurrency = BigDecimal.ZERO;
    private String commercialDocNumber;
    private BigDecimal allocatedTransportByn = BigDecimal.ZERO;
    private BigDecimal ktsAdjustmentByn = BigDecimal.ZERO;
    private BigDecimal customsValueByn = BigDecimal.ZERO;

    public DeclarationItem() {
    }

    public Integer getDeclarationId() { return declarationId; }
    public void setDeclarationId(Integer declarationId) { this.declarationId = declarationId; }

    public int getItemNumber() { return itemNumber; }
    public void setItemNumber(int itemNumber) { this.itemNumber = itemNumber; }

    public Integer getProductId() { return productId; }
    public void setProductId(Integer productId) { this.productId = productId; }

    public String getTnvedCode() { return tnvedCode; }
    public void setTnvedCode(String tnvedCode) { this.tnvedCode = tnvedCode; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOriginCountryCode() { return originCountryCode; }
    public void setOriginCountryCode(String originCountryCode) { this.originCountryCode = originCountryCode; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }

    public BigDecimal getGrossWeightKg() { return grossWeightKg; }
    public void setGrossWeightKg(BigDecimal grossWeightKg) { this.grossWeightKg = grossWeightKg; }

    public BigDecimal getNetWeightKg() { return netWeightKg; }
    public void setNetWeightKg(BigDecimal netWeightKg) { this.netWeightKg = netWeightKg; }

    public BigDecimal getInvoiceValueCurrency() { return invoiceValueCurrency; }
    public void setInvoiceValueCurrency(BigDecimal invoiceValueCurrency) { this.invoiceValueCurrency = invoiceValueCurrency; }

    public String getCommercialDocNumber() { return commercialDocNumber; }
    public void setCommercialDocNumber(String commercialDocNumber) { this.commercialDocNumber = commercialDocNumber; }

    public BigDecimal getAllocatedTransportByn() { return allocatedTransportByn; }
    public void setAllocatedTransportByn(BigDecimal allocatedTransportByn) { this.allocatedTransportByn = allocatedTransportByn; }

    public BigDecimal getKtsAdjustmentByn() { return ktsAdjustmentByn; }
    public void setKtsAdjustmentByn(BigDecimal ktsAdjustmentByn) { this.ktsAdjustmentByn = ktsAdjustmentByn; }

    public BigDecimal getCustomsValueByn() { return customsValueByn; }
    public void setCustomsValueByn(BigDecimal customsValueByn) { this.customsValueByn = customsValueByn; }
}