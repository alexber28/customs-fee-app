package by.bsuir.customs.common.model;

import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CustomsDeclaration implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String registrationNumber;
    private ProcedureType procedureType = ProcedureType.IM40;
    private DeclarationStatus status = DeclarationStatus.DRAFT;

    private Integer declarantId;
    private String declarantName;
    private Integer inspectorId;
    private String inspectorName;

    private Integer consignorId;
    private String consignorName;
    private Integer consigneeId;
    private String consigneeName;

    private String tradingCountryCode;
    private String dispatchCountryCode;
    private String destinationCountryCode;
    private String incotermsCode = "DAP";
    private String transportInfo = "АВТО";
    private String customsOfficeCode = "06529 Минская региональная таможня";
    private int totalPackages = 1;

    private String contractCurrencyCode = "EUR";
    private BigDecimal appliedExchangeRate = BigDecimal.ONE;
    private BigDecimal transportCostsCurrency = BigDecimal.ZERO;

    private Integer escortFeeRateId;
    private int escortHours;

    private BigDecimal totalInvoiceAmount = BigDecimal.ZERO;
    private BigDecimal totalCustomsValueByn = BigDecimal.ZERO;
    private BigDecimal totalFeeByn = BigDecimal.ZERO;
    private BigDecimal totalPaymentsByn = BigDecimal.ZERO;

    private String inspectorComment;
    private LocalDateTime createdAt;
    private LocalDateTime submittedAt;
    private LocalDateTime decidedAt;

    private List<DeclarationItem> items = new ArrayList<>();
    private List<AbstractCustomsPayment> payments = new ArrayList<>();

    public CustomsDeclaration() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public ProcedureType getProcedureType() { return procedureType; }
    public void setProcedureType(ProcedureType procedureType) { this.procedureType = procedureType; }

    public DeclarationStatus getStatus() { return status; }
    public void setStatus(DeclarationStatus status) { this.status = status; }

    public Integer getDeclarantId() { return declarantId; }
    public void setDeclarantId(Integer declarantId) { this.declarantId = declarantId; }

    public String getDeclarantName() { return declarantName; }
    public void setDeclarantName(String declarantName) { this.declarantName = declarantName; }

    public Integer getInspectorId() { return inspectorId; }
    public void setInspectorId(Integer inspectorId) { this.inspectorId = inspectorId; }

    public String getInspectorName() { return inspectorName; }
    public void setInspectorName(String inspectorName) { this.inspectorName = inspectorName; }

    public Integer getConsignorId() { return consignorId; }
    public void setConsignorId(Integer consignorId) { this.consignorId = consignorId; }

    public String getConsignorName() { return consignorName; }
    public void setConsignorName(String consignorName) { this.consignorName = consignorName; }

    public Integer getConsigneeId() { return consigneeId; }
    public void setConsigneeId(Integer consigneeId) { this.consigneeId = consigneeId; }

    public String getConsigneeName() { return consigneeName; }
    public void setConsigneeName(String consigneeName) { this.consigneeName = consigneeName; }

    public String getTradingCountryCode() { return tradingCountryCode; }
    public void setTradingCountryCode(String tradingCountryCode) { this.tradingCountryCode = tradingCountryCode; }

    public String getDispatchCountryCode() { return dispatchCountryCode; }
    public void setDispatchCountryCode(String dispatchCountryCode) { this.dispatchCountryCode = dispatchCountryCode; }

    public String getDestinationCountryCode() { return destinationCountryCode; }
    public void setDestinationCountryCode(String destinationCountryCode) { this.destinationCountryCode = destinationCountryCode; }

    public String getIncotermsCode() { return incotermsCode; }
    public void setIncotermsCode(String incotermsCode) { this.incotermsCode = incotermsCode; }

    public String getTransportInfo() { return transportInfo; }
    public void setTransportInfo(String transportInfo) { this.transportInfo = transportInfo; }

    public String getCustomsOfficeCode() { return customsOfficeCode; }
    public void setCustomsOfficeCode(String customsOfficeCode) { this.customsOfficeCode = customsOfficeCode; }

    public int getTotalPackages() { return totalPackages; }
    public void setTotalPackages(int totalPackages) { this.totalPackages = totalPackages; }

    public String getContractCurrencyCode() { return contractCurrencyCode; }
    public void setContractCurrencyCode(String contractCurrencyCode) { this.contractCurrencyCode = contractCurrencyCode; }

    public BigDecimal getAppliedExchangeRate() { return appliedExchangeRate; }
    public void setAppliedExchangeRate(BigDecimal appliedExchangeRate) { this.appliedExchangeRate = appliedExchangeRate; }

    public BigDecimal getTransportCostsCurrency() { return transportCostsCurrency; }
    public void setTransportCostsCurrency(BigDecimal transportCostsCurrency) { this.transportCostsCurrency = transportCostsCurrency; }

    public Integer getEscortFeeRateId() { return escortFeeRateId; }
    public void setEscortFeeRateId(Integer escortFeeRateId) { this.escortFeeRateId = escortFeeRateId; }

    public int getEscortHours() { return escortHours; }
    public void setEscortHours(int escortHours) { this.escortHours = escortHours; }

    public BigDecimal getTotalInvoiceAmount() { return totalInvoiceAmount; }
    public void setTotalInvoiceAmount(BigDecimal totalInvoiceAmount) { this.totalInvoiceAmount = totalInvoiceAmount; }

    public BigDecimal getTotalCustomsValueByn() { return totalCustomsValueByn; }
    public void setTotalCustomsValueByn(BigDecimal totalCustomsValueByn) { this.totalCustomsValueByn = totalCustomsValueByn; }

    public BigDecimal getTotalFeeByn() { return totalFeeByn; }
    public void setTotalFeeByn(BigDecimal totalFeeByn) { this.totalFeeByn = totalFeeByn; }

    public BigDecimal getTotalPaymentsByn() { return totalPaymentsByn; }
    public void setTotalPaymentsByn(BigDecimal totalPaymentsByn) { this.totalPaymentsByn = totalPaymentsByn; }

    public String getInspectorComment() { return inspectorComment; }
    public void setInspectorComment(String inspectorComment) { this.inspectorComment = inspectorComment; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }

    public List<DeclarationItem> getItems() { return items; }
    public void setItems(List<DeclarationItem> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    public List<AbstractCustomsPayment> getPayments() { return payments; }
    public void setPayments(List<AbstractCustomsPayment> payments) {
        this.payments = payments != null ? payments : new ArrayList<>();
    }
}