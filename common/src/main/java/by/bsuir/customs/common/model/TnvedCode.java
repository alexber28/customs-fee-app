package by.bsuir.customs.common.model;

import by.bsuir.customs.common.enums.DutyRateType;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

public class TnvedCode implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String code;
    private String name;
    private Integer feeRateId;
    private DutyRateType dutyRateType;
    private BigDecimal importDutyPercent = BigDecimal.ZERO;
    private BigDecimal importDutySpecificEur = BigDecimal.ZERO;
    private BigDecimal exportDutyPercent = BigDecimal.ZERO;
    private BigDecimal exciseRateByn = BigDecimal.ZERO;
    private BigDecimal vatRatePercent = BigDecimal.valueOf(20);

    public TnvedCode() {
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getFeeRateId() { return feeRateId; }
    public void setFeeRateId(Integer feeRateId) { this.feeRateId = feeRateId; }

    public DutyRateType getDutyRateType() { return dutyRateType; }
    public void setDutyRateType(DutyRateType dutyRateType) { this.dutyRateType = dutyRateType; }

    public BigDecimal getImportDutyPercent() { return importDutyPercent; }
    public void setImportDutyPercent(BigDecimal importDutyPercent) { this.importDutyPercent = importDutyPercent; }

    public BigDecimal getImportDutySpecificEur() { return importDutySpecificEur; }
    public void setImportDutySpecificEur(BigDecimal importDutySpecificEur) { this.importDutySpecificEur = importDutySpecificEur; }

    public BigDecimal getExportDutyPercent() { return exportDutyPercent; }
    public void setExportDutyPercent(BigDecimal exportDutyPercent) { this.exportDutyPercent = exportDutyPercent; }

    public BigDecimal getExciseRateByn() { return exciseRateByn; }
    public void setExciseRateByn(BigDecimal exciseRateByn) { this.exciseRateByn = exciseRateByn; }

    public BigDecimal getVatRatePercent() { return vatRatePercent; }
    public void setVatRatePercent(BigDecimal vatRatePercent) { this.vatRatePercent = vatRatePercent; }

    @Override
    public String toString() {
        return code + " — " + name;
    }
}