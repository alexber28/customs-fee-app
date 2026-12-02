package by.bsuir.customs.server.service;

import by.bsuir.customs.common.dto.ExportDocumentDto;
import by.bsuir.customs.common.exception.CustomsSystemException;
import by.bsuir.customs.common.model.Counterparty;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.DeclarationItem;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import by.bsuir.customs.server.dao.CounterpartyDao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Сервис формирования электронной копии ДТ (XML) и печатного бланка (HTML) по шаблонам (Функция 9).
 */
public class ExportService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final CounterpartyDao counterpartyDao;

    public ExportService() {
        this.counterpartyDao = new CounterpartyDao();
    }

    public ExportDocumentDto exportDeclaration(CustomsDeclaration d) throws CustomsSystemException {
        try {
            Counterparty consignor = counterpartyDao.findById(d.getConsignorId())
                    .orElse(new Counterparty(0, "-", d.getConsignorName(), d.getDispatchCountryCode(), "-", false));
            Counterparty consignee = counterpartyDao.findById(d.getConsigneeId())
                    .orElse(new Counterparty(0, "-", d.getConsigneeName(), d.getDestinationCountryCode(), "-", true));

            String xmlTemplate = loadTemplate("templates/declaration_template.xml");
            String htmlTemplate = loadTemplate("templates/declaration_print.html");

            Map<String, String> commonPlaceholders = buildCommonPlaceholders(d, consignor, consignee);

            String xmlContent = applyPlaceholders(xmlTemplate, commonPlaceholders, true)
                    .replace("{{GOODS_ITEMS_XML}}", buildGoodsXml(d))
                    .replace("{{PAYMENTS_XML}}", buildPaymentsXml(d));

            String htmlContent = applyPlaceholders(htmlTemplate, commonPlaceholders, true)
                    .replace("{{GOODS_ROWS_HTML}}", buildGoodsHtml(d))
                    .replace("{{PAYMENT_ROWS_HTML}}", buildPaymentsHtml(d));

            String safeReg = (d.getRegistrationNumber() != null ? d.getRegistrationNumber() : "DRAFT_" + d.getId())
                    .replace("/", "_");

            return new ExportDocumentDto(
                    d.getRegistrationNumber(),
                    "DT_" + safeReg + ".xml",
                    xmlContent,
                    "DT_" + safeReg + "_print.html",
                    htmlContent
            );
        } catch (SQLException | IOException e) {
            throw new CustomsSystemException("Ошибка генерации выходных документов декларации: " + e.getMessage(), e);
        }
    }

    private Map<String, String> buildCommonPlaceholders(CustomsDeclaration d, Counterparty out, Counterparty in) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("{{CUSTOMS_OFFICE}}", safe(d.getCustomsOfficeCode()));
        map.put("{{REG_NUMBER}}", safe(d.getRegistrationNumber()));
        map.put("{{PROCEDURE_CODE}}", d.getProcedureType().getShortCode());
        map.put("{{PROCEDURE_NAME}}", d.getProcedureType().getFullName());
        map.put("{{STATUS_NAME}}", d.getStatus().getDisplayName());
        map.put("{{CREATED_AT}}", d.getCreatedAt() != null ? d.getCreatedAt().format(DT_FMT) : "-");
        map.put("{{SUBMITTED_AT}}", d.getSubmittedAt() != null ? d.getSubmittedAt().format(DT_FMT) : "-");
        map.put("{{DECIDED_AT}}", d.getDecidedAt() != null ? d.getDecidedAt().format(DT_FMT) : "-");

        map.put("{{CONSIGNOR_TAX_ID}}", safe(out.getTaxId()));
        map.put("{{CONSIGNOR_NAME}}", safe(out.getName()));
        map.put("{{CONSIGNOR_COUNTRY}}", safe(out.getCountryCode()));
        map.put("{{CONSIGNOR_ADDRESS}}", safe(out.getAddress()));

        map.put("{{CONSIGNEE_TAX_ID}}", safe(in.getTaxId()));
        map.put("{{CONSIGNEE_NAME}}", safe(in.getName()));
        map.put("{{CONSIGNEE_COUNTRY}}", safe(in.getCountryCode()));
        map.put("{{CONSIGNEE_ADDRESS}}", safe(in.getAddress()));

        map.put("{{DECLARANT_NAME}}", safe(d.getDeclarantName()));
        map.put("{{INSPECTOR_NAME}}", d.getInspectorName() != null ? d.getInspectorName() : "Не назначен");
        map.put("{{INSPECTOR_COMMENT}}", d.getInspectorComment() != null ? d.getInspectorComment() : "Без замечаний");

        map.put("{{TOTAL_ITEMS}}", String.valueOf(d.getItems().size()));
        map.put("{{TOTAL_PACKAGES}}", String.valueOf(d.getTotalPackages()));
        map.put("{{TRADING_COUNTRY}}", safe(d.getTradingCountryCode()));
        map.put("{{DISPATCH_COUNTRY}}", safe(d.getDispatchCountryCode()));
        map.put("{{DESTINATION_COUNTRY}}", safe(d.getDestinationCountryCode()));
        map.put("{{TRANSPORT_INFO}}", safe(d.getTransportInfo()));
        map.put("{{INCOTERMS}}", safe(d.getIncotermsCode()));
        map.put("{{CURRENCY_CODE}}", safe(d.getContractCurrencyCode()));
        map.put("{{TOTAL_INVOICE}}", String.valueOf(d.getTotalInvoiceAmount()));
        map.put("{{EXCHANGE_RATE}}", String.valueOf(d.getAppliedExchangeRate()));
        map.put("{{TRANSPORT_COSTS}}", String.valueOf(d.getTransportCostsCurrency()));
        map.put("{{TOTAL_CUSTOMS_VALUE_BYN}}", String.valueOf(d.getTotalCustomsValueByn()));
        map.put("{{TOTAL_FEES_BYN}}", String.valueOf(d.getTotalFeeByn()));
        map.put("{{TOTAL_PAYMENTS_BYN}}", String.valueOf(d.getTotalPaymentsByn()));
        return map;
    }

    private String buildGoodsXml(CustomsDeclaration d) {
        StringBuilder sb = new StringBuilder();
        for (DeclarationItem item : d.getItems()) {
            sb.append("        <ESADout_Goods>\n")
                    .append("            <Box32_GoodsNumeric>").append(item.getItemNumber()).append("</Box32_GoodsNumeric>\n")
                    .append("            <Box33_GoodsTNVEDCode>").append(escape(item.getTnvedCode())).append("</Box33_GoodsTNVEDCode>\n")
                    .append("            <Box31_GoodsDescription>").append(escape(item.getDescription())).append("</Box31_GoodsDescription>\n")
                    .append("            <SupplementaryQuantity unit=\"").append(escape(item.getUnitName())).append("\">")
                    .append(item.getQuantity()).append("</SupplementaryQuantity>\n")
                    .append("            <Box34_OriginCountryCode>").append(escape(item.getOriginCountryCode())).append("</Box34_OriginCountryCode>\n")
                    .append("            <Box35_GrossWeightQuantity>").append(item.getGrossWeightKg()).append("</Box35_GrossWeightQuantity>\n")
                    .append("            <Box38_NetWeightQuantity>").append(item.getNetWeightKg()).append("</Box38_NetWeightQuantity>\n")
                    .append("            <Box42_InvoicedCost>").append(item.getInvoiceValueCurrency()).append("</Box42_InvoicedCost>\n")
                    .append("            <AllocatedTransportBYN>").append(item.getAllocatedTransportByn()).append("</AllocatedTransportBYN>\n")
                    .append("            <KTSAdjustmentBYN>").append(item.getKtsAdjustmentByn()).append("</KTSAdjustmentBYN>\n")
                    .append("            <Box45_CustomsCostBYN>").append(item.getCustomsValueByn()).append("</Box45_CustomsCostBYN>\n")
                    .append("            <Box44_CommercialDoc>").append(escape(safe(item.getCommercialDocNumber()))).append("</Box44_CommercialDoc>\n")
                    .append("        </ESADout_Goods>\n");
        }
        return sb.toString();
    }

    private String buildPaymentsXml(CustomsDeclaration d) {
        StringBuilder sb = new StringBuilder();
        for (AbstractCustomsPayment p : d.getPayments()) {
            sb.append("        <PaymentCalculation>\n")
                    .append("            <GoodsNumeric>").append(p.getItemNumber() != null ? p.getItemNumber() : "ОБЩИЙ").append("</GoodsNumeric>\n")
                    .append("            <PaymentModeCode>").append(escape(p.getPaymentTypeCode())).append("</PaymentModeCode>\n")
                    .append("            <PaymentName>").append(escape(p.getPaymentName())).append("</PaymentName>\n")
                    .append("            <TaxBase>").append(p.getTaxBase()).append("</TaxBase>\n")
                    .append("            <Rate>").append(escape(p.getRateDescription())).append("</Rate>\n")
                    .append("            <PaymentAmountBYN>").append(p.getAmountByn()).append("</PaymentAmountBYN>\n")
                    .append("        </PaymentCalculation>\n");
        }
        return sb.toString();
    }

    private String buildGoodsHtml(CustomsDeclaration d) {
        StringBuilder sb = new StringBuilder();
        for (DeclarationItem item : d.getItems()) {
            sb.append("<tr>")
                    .append("<td>").append(item.getItemNumber()).append("</td>")
                    .append("<td class=\"val\">").append(escape(item.getTnvedCode())).append("</td>")
                    .append("<td>").append(escape(item.getDescription()))
                    .append(" (").append(item.getQuantity()).append(" ").append(escape(item.getUnitName())).append(")")
                    .append(item.getCommercialDocNumber() != null && !item.getCommercialDocNumber().isBlank()
                            ? "<br><small>Док. (гр.44): " + escape(item.getCommercialDocNumber()) + "</small>" : "")
                    .append("</td>")
                    .append("<td>").append(escape(item.getOriginCountryCode())).append("</td>")
                    .append("<td class=\"right\">").append(item.getGrossWeightKg()).append("</td>")
                    .append("<td class=\"right\">").append(item.getNetWeightKg()).append("</td>")
                    .append("<td class=\"right\">").append(item.getInvoiceValueCurrency()).append("</td>")
                    .append("<td class=\"right val\">").append(item.getCustomsValueByn())
                    .append(item.getKtsAdjustmentByn() != null && item.getKtsAdjustmentByn().signum() != 0
                            ? "<br><small>(в т.ч. КТС: " + item.getKtsAdjustmentByn() + ")</small>" : "")
                    .append("</td>")
                    .append("</tr>\n");
        }
        return sb.toString();
    }

    private String buildPaymentsHtml(CustomsDeclaration d) {
        StringBuilder sb = new StringBuilder();
        for (AbstractCustomsPayment p : d.getPayments()) {
            sb.append("<tr>")
                    .append("<td>").append(p.getItemNumber() != null ? "Товар №" + p.getItemNumber() : "ДТ (общий)").append("</td>")
                    .append("<td><strong>").append(escape(p.getPaymentTypeCode())).append("</strong> — ")
                    .append(escape(p.getPaymentName())).append("</td>")
                    .append("<td class=\"right\">").append(p.getTaxBase()).append("</td>")
                    .append("<td>").append(escape(p.getRateDescription())).append("</td>")
                    .append("<td class=\"right val\">").append(p.getAmountByn()).append("</td>")
                    .append("</tr>\n");
        }
        return sb.toString();
    }

    private String loadTemplate(String resourcePath) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Не найден шаблон ресурса: " + resourcePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String applyPlaceholders(String template, Map<String, String> values, boolean escapeXml) {
        String res = template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            String val = escapeXml ? escape(e.getValue()) : e.getValue();
            res = res.replace(e.getKey(), val);
        }
        return res;
    }

    private String safe(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}