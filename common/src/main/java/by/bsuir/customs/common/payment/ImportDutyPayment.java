package by.bsuir.customs.common.payment;

import by.bsuir.customs.common.enums.DutyRateType;

import java.io.Serial;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Ввозная таможенная пошлина (код 2010: адвалорная, специфическая или комбинированная).
 */
public class ImportDutyPayment extends AbstractCustomsPayment {
    @Serial
    private static final long serialVersionUID = 1L;
    public static final String CODE = "2010";
    public static final String DEFAULT_NAME = "Ввозная таможенная пошлина";

    private DutyRateType dutyRateType;
    private BigDecimal adValoremPercent;
    private BigDecimal specificEurPerKg;
    private BigDecimal netWeightKg;
    private BigDecimal eurExchangeRate;

    public ImportDutyPayment() {
        super();
        setPaymentTypeCode(CODE);
        setPaymentName(DEFAULT_NAME);
        this.dutyRateType = DutyRateType.AD_VALOREM;
        this.adValoremPercent = BigDecimal.ZERO;
        this.specificEurPerKg = BigDecimal.ZERO;
        this.netWeightKg = BigDecimal.ZERO;
        this.eurExchangeRate = BigDecimal.ONE;
    }

    public ImportDutyPayment(Integer declarationId, Integer itemNumber, BigDecimal customsValueByn,
                             DutyRateType dutyRateType, BigDecimal adValoremPercent,
                             BigDecimal specificEurPerKg, BigDecimal netWeightKg, BigDecimal eurExchangeRate) {
        super(declarationId, itemNumber, CODE, DEFAULT_NAME,
                dutyRateType == DutyRateType.SPECIFIC ? netWeightKg : customsValueByn);
        this.dutyRateType = dutyRateType;
        this.adValoremPercent = adValoremPercent != null ? adValoremPercent : BigDecimal.ZERO;
        this.specificEurPerKg = specificEurPerKg != null ? specificEurPerKg : BigDecimal.ZERO;
        this.netWeightKg = netWeightKg != null ? netWeightKg : BigDecimal.ZERO;
        this.eurExchangeRate = eurExchangeRate != null ? eurExchangeRate : BigDecimal.ONE;
        calculateAndApply();
    }

    @Override
    public BigDecimal calculateAmount() {
        BigDecimal adValoremAmount = getTaxBase()
                .multiply(adValoremPercent)
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

        BigDecimal specificAmount = netWeightKg
                .multiply(specificEurPerKg)
                .multiply(eurExchangeRate);

        return switch (dutyRateType) {
            case AD_VALOREM -> roundByn(adValoremAmount);
            case SPECIFIC -> roundByn(specificAmount);
            case COMBINED -> roundByn(adValoremAmount.max(specificAmount));
        };
    }

    @Override
    public String buildRateDescription() {
        return switch (dutyRateType) {
            case AD_VALOREM -> roundByn(adValoremPercent) + " %";
            case SPECIFIC -> roundByn(specificEurPerKg) + " EUR/кг";
            case COMBINED -> roundByn(adValoremPercent) + " %, но не менее " + roundByn(specificEurPerKg) + " EUR/кг";
        };
    }

    public DutyRateType getDutyRateType() { return dutyRateType; }
    public void setDutyRateType(DutyRateType dutyRateType) { this.dutyRateType = dutyRateType; }

    public BigDecimal getAdValoremPercent() { return adValoremPercent; }
    public void setAdValoremPercent(BigDecimal adValoremPercent) { this.adValoremPercent = adValoremPercent; }

    public BigDecimal getSpecificEurPerKg() { return specificEurPerKg; }
    public void setSpecificEurPerKg(BigDecimal specificEurPerKg) { this.specificEurPerKg = specificEurPerKg; }

    public BigDecimal getNetWeightKg() { return netWeightKg; }
    public void setNetWeightKg(BigDecimal netWeightKg) { this.netWeightKg = netWeightKg; }

    public BigDecimal getEurExchangeRate() { return eurExchangeRate; }
    public void setEurExchangeRate(BigDecimal eurExchangeRate) { this.eurExchangeRate = eurExchangeRate; }
}