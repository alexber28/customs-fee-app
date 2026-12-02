package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.dto.DeclarationSearchFilter;
import by.bsuir.customs.common.dto.PaymentReportSummaryDto;
import by.bsuir.customs.common.enums.DeclarationStatus;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.DeclarationItem;
import by.bsuir.customs.common.model.DeclarationStatusHistory;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import by.bsuir.customs.common.payment.GenericPaymentRecord;
import by.bsuir.customs.server.db.DatabaseManager;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DeclarationDao {

    private static final String BASE_SELECT = """
            SELECT d.*,
                   u_decl.full_name AS declarant_name,
                   u_insp.full_name AS inspector_name,
                   cp_out.name AS consignor_name,
                   cp_in.name AS consignee_name
            FROM customs_declarations d
            JOIN users u_decl ON d.declarant_id = u_decl.id
            LEFT JOIN users u_insp ON d.inspector_id = u_insp.id
            JOIN counterparties cp_out ON d.consignor_id = cp_out.id
            JOIN counterparties cp_in ON d.consignee_id = cp_in.id
            """;

    /**
     * Многокритериальный поиск и фильтрация деклараций (Функция 2).
     */
    public List<CustomsDeclaration> search(DeclarationSearchFilter filter, Integer restrictToDeclarantId) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (restrictToDeclarantId != null) {
            sql.append(" AND d.declarant_id = ? ");
            params.add(restrictToDeclarantId);
        }
        if (filter != null) {
            if (filter.registrationNumberQuery() != null && !filter.registrationNumberQuery().isBlank()) {
                sql.append(" AND LOWER(COALESCE(d.registration_number, '')) LIKE ? ");
                params.add("%" + filter.registrationNumberQuery().trim().toLowerCase() + "%");
            }
            if (filter.counterpartyQuery() != null && !filter.counterpartyQuery().isBlank()) {
                String q = "%" + filter.counterpartyQuery().trim().toLowerCase() + "%";
                sql.append(" AND (LOWER(cp_out.name) LIKE ? OR LOWER(cp_in.name) LIKE ?) ");
                params.add(q);
                params.add(q);
            }
            if (filter.procedureType() != null) {
                sql.append(" AND d.procedure_type = ? ");
                params.add(filter.procedureType().name());
            }
            if (filter.status() != null) {
                sql.append(" AND d.status = ? ");
                params.add(filter.status().name());
            }
            if (filter.dateFrom() != null) {
                sql.append(" AND d.created_at >= ? ");
                params.add(Timestamp.valueOf(filter.dateFrom().atStartOfDay()));
            }
            if (filter.dateTo() != null) {
                sql.append(" AND d.created_at < ? ");
                params.add(Timestamp.valueOf(filter.dateTo().plusDays(1).atStartOfDay()));
            }
        }
        sql.append(" ORDER BY d.created_at DESC, d.id DESC ");

        List<CustomsDeclaration> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapHeader(rs));
                }
            }
        }
        return list;
    }

    /**
     * Полная загрузка декларации с товарными позициями и рассчитанными платежами.
     */
    public Optional<CustomsDeclaration> findFullById(int id) throws SQLException {
        String sql = BASE_SELECT + " WHERE d.id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                CustomsDeclaration decl = mapHeader(rs);
                decl.setItems(loadItems(conn, id));
                decl.setPayments(loadPayments(conn, id));
                return Optional.of(decl);
            }
        }
    }

    public List<CustomsDeclaration> findAllByStatusFull(DeclarationStatus status) throws SQLException {
        String sql = "SELECT id FROM customs_declarations WHERE status = ?";
        List<Integer> ids = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("id"));
                }
            }
        }
        List<CustomsDeclaration> result = new ArrayList<>();
        for (Integer id : ids) {
            findFullById(id).ifPresent(result::add);
        }
        return result;
    }

    /**
     * Атомарное транзакционное сохранение декларации, позиций, платежей и записи аудита.
     */
    public CustomsDeclaration saveFullTransactional(CustomsDeclaration decl,
                                                    Integer actorUserId,
                                                    DeclarationStatus oldStatusOrNull,
                                                    String historyCommentOrNull) throws SQLException {
        try (Connection conn = DatabaseManager.getInstance().getConnection()) {
            conn.setAutoCommit(false);
            try {
                boolean isNew = (decl.getId() == null);
                if (isNew) {
                    insertHeader(conn, decl);
                    if (decl.getRegistrationNumber() == null || decl.getRegistrationNumber().isBlank()) {
                        String regNum = generateRegistrationNumber(decl.getCustomsOfficeCode(), decl.getId());
                        decl.setRegistrationNumber(regNum);
                        try (PreparedStatement ps = conn.prepareStatement(
                                "UPDATE customs_declarations SET registration_number = ? WHERE id = ?")) {
                            ps.setString(1, regNum);
                            ps.setInt(2, decl.getId());
                            ps.executeUpdate();
                        }
                    }
                } else {
                    updateHeader(conn, decl);
                }

                replaceItemsAndPayments(conn, decl);

                if (historyCommentOrNull != null && actorUserId != null) {
                    insertHistory(conn, decl.getId(), actorUserId, oldStatusOrNull, decl.getStatus(), historyCommentOrNull);
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return findFullById(decl.getId()).orElse(decl);
    }

    public void deleteDraftById(int declarationId) throws SQLException {
        String sql = "DELETE FROM customs_declarations WHERE id = ? AND status = 'DRAFT'";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, declarationId);
            ps.executeUpdate();
        }
    }

    /**
     * Журнал истории статусов (Функция 13).
     */
    public List<DeclarationStatusHistory> findStatusHistory(Integer declarationIdOrNull) throws SQLException {
        String sql = """
                SELECT h.id, h.declaration_id, d.registration_number, h.changed_by_user_id,
                       u.full_name, h.old_status, h.new_status, h.comment, h.changed_at
                FROM declaration_status_history h
                JOIN customs_declarations d ON h.declaration_id = d.id
                JOIN users u ON h.changed_by_user_id = u.id
                """ + (declarationIdOrNull != null ? " WHERE h.declaration_id = ? " : "") +
                " ORDER BY h.changed_at DESC, h.id DESC";

        List<DeclarationStatusHistory> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (declarationIdOrNull != null) {
                ps.setInt(1, declarationIdOrNull);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DeclarationStatusHistory h = new DeclarationStatusHistory();
                    h.setId(rs.getInt("id"));
                    h.setDeclarationId(rs.getInt("declaration_id"));
                    h.setRegistrationNumber(rs.getString("registration_number"));
                    h.setChangedByUserId(rs.getInt("changed_by_user_id"));
                    h.setChangedByFullName(rs.getString("full_name"));
                    String oldSt = rs.getString("old_status");
                    if (oldSt != null) h.setOldStatus(DeclarationStatus.valueOf(oldSt));
                    h.setNewStatus(DeclarationStatus.valueOf(rs.getString("new_status")));
                    h.setComment(rs.getString("comment"));
                    h.setChangedAt(rs.getTimestamp("changed_at").toLocalDateTime());
                    list.add(h);
                }
            }
        }
        return list;
    }

    /**
     * Сводный аналитический отчёт по начисленным сборам и платежам за период (Функция 13).
     */
    public PaymentReportSummaryDto buildPaymentReport(LocalDate from, LocalDate to) throws SQLException {
        LocalDate effectiveFrom = from != null ? from : LocalDate.now().minusMonths(1);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();

        Timestamp tsFrom = Timestamp.valueOf(effectiveFrom.atStartOfDay());
        Timestamp tsTo = Timestamp.valueOf(effectiveTo.plusDays(1).atStartOfDay());

        int totalDecls = 0;
        int releasedDecls = 0;
        Map<String, BigDecimal> byProcedure = new LinkedHashMap<>();
        for (ProcedureType pt : ProcedureType.values()) {
            byProcedure.put(pt.name(), BigDecimal.ZERO.setScale(2));
        }

        String declSql = """
                SELECT procedure_type, status, total_payments_byn
                FROM customs_declarations
                WHERE created_at >= ? AND created_at < ?
                """;

        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(declSql)) {
            ps.setTimestamp(1, tsFrom);
            ps.setTimestamp(2, tsTo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totalDecls++;
                    String status = rs.getString("status");
                    if ("RELEASED".equals(status)) {
                        releasedDecls++;
                    }
                    if (!"REJECTED".equals(status)) {
                        String proc = rs.getString("procedure_type");
                        BigDecimal amount = rs.getBigDecimal("total_payments_byn");
                        byProcedure.merge(proc, amount, BigDecimal::add);
                    }
                }
            }
        }

        BigDecimal fees = BigDecimal.ZERO.setScale(2);
        BigDecimal duties = BigDecimal.ZERO.setScale(2);
        BigDecimal excise = BigDecimal.ZERO.setScale(2);
        BigDecimal vat = BigDecimal.ZERO.setScale(2);

        String paySql = """
                SELECT p.payment_type_code, COALESCE(SUM(p.amount_byn), 0) AS total_amt
                FROM declaration_payments p
                JOIN customs_declarations d ON p.declaration_id = d.id
                WHERE d.created_at >= ? AND d.created_at < ? AND d.status <> 'REJECTED'
                GROUP BY p.payment_type_code
                """;

        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(paySql)) {
            ps.setTimestamp(1, tsFrom);
            ps.setTimestamp(2, tsTo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String code = rs.getString("payment_type_code").trim();
                    BigDecimal sum = rs.getBigDecimal("total_amt");
                    switch (code) {
                        case "1010", "1020" -> fees = fees.add(sum);
                        case "2010", "2030" -> duties = duties.add(sum);
                        case "4010" -> excise = excise.add(sum);
                        case "5010" -> vat = vat.add(sum);
                    }
                }
            }
        }

        BigDecimal grandTotal = fees.add(duties).add(excise).add(vat);
        return new PaymentReportSummaryDto(
                effectiveFrom, effectiveTo,
                totalDecls, releasedDecls,
                fees, duties, excise, vat, grandTotal, byProcedure
        );
    }

    private void insertHeader(Connection conn, CustomsDeclaration d) throws SQLException {
        String sql = """
                INSERT INTO customs_declarations (
                    registration_number, procedure_type, status, declarant_id, inspector_id,
                    consignor_id, consignee_id, trading_country_code, dispatch_country_code, destination_country_code,
                    incoterms_code, transport_info, customs_office_code, total_packages,
                    contract_currency_code, applied_exchange_rate, transport_costs_currency,
                    escort_fee_rate_id, escort_hours, total_invoice_amount, total_customs_value_byn,
                    total_fee_byn, total_payments_byn, inspector_comment, submitted_at, decided_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id, created_at
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindHeaderParams(ps, d);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    d.setId(rs.getInt("id"));
                    d.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                }
            }
        }
    }

    private void updateHeader(Connection conn, CustomsDeclaration d) throws SQLException {
        String sql = """
                UPDATE customs_declarations SET
                    registration_number = ?, procedure_type = ?, status = ?, declarant_id = ?, inspector_id = ?,
                    consignor_id = ?, consignee_id = ?, trading_country_code = ?, dispatch_country_code = ?, destination_country_code = ?,
                    incoterms_code = ?, transport_info = ?, customs_office_code = ?, total_packages = ?,
                    contract_currency_code = ?, applied_exchange_rate = ?, transport_costs_currency = ?,
                    escort_fee_rate_id = ?, escort_hours = ?, total_invoice_amount = ?, total_customs_value_byn = ?,
                    total_fee_byn = ?, total_payments_byn = ?, inspector_comment = ?, submitted_at = ?, decided_at = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindHeaderParams(ps, d);
            ps.setInt(27, d.getId());
            ps.executeUpdate();
        }
    }

    private void bindHeaderParams(PreparedStatement ps, CustomsDeclaration d) throws SQLException {
        ps.setString(1, d.getRegistrationNumber());
        ps.setString(2, d.getProcedureType().name());
        ps.setString(3, d.getStatus().name());
        ps.setInt(4, d.getDeclarantId());
        if (d.getInspectorId() != null) ps.setInt(5, d.getInspectorId()); else ps.setNull(5, Types.INTEGER);
        ps.setInt(6, d.getConsignorId());
        ps.setInt(7, d.getConsigneeId());
        ps.setString(8, d.getTradingCountryCode().trim().toUpperCase());
        ps.setString(9, d.getDispatchCountryCode().trim().toUpperCase());
        ps.setString(10, d.getDestinationCountryCode().trim().toUpperCase());
        ps.setString(11, d.getIncotermsCode().trim().toUpperCase());
        ps.setString(12, d.getTransportInfo());
        ps.setString(13, d.getCustomsOfficeCode());
        ps.setInt(14, d.getTotalPackages());
        ps.setString(15, d.getContractCurrencyCode().trim().toUpperCase());
        ps.setBigDecimal(16, d.getAppliedExchangeRate());
        ps.setBigDecimal(17, d.getTransportCostsCurrency());
        if (d.getEscortFeeRateId() != null) ps.setInt(18, d.getEscortFeeRateId()); else ps.setNull(18, Types.INTEGER);
        ps.setInt(19, d.getEscortHours());
        ps.setBigDecimal(20, d.getTotalInvoiceAmount());
        ps.setBigDecimal(21, d.getTotalCustomsValueByn());
        ps.setBigDecimal(22, d.getTotalFeeByn());
        ps.setBigDecimal(23, d.getTotalPaymentsByn());
        ps.setString(24, d.getInspectorComment());
        ps.setTimestamp(25, d.getSubmittedAt() != null ? Timestamp.valueOf(d.getSubmittedAt()) : null);
        ps.setTimestamp(26, d.getDecidedAt() != null ? Timestamp.valueOf(d.getDecidedAt()) : null);
    }

    private void replaceItemsAndPayments(Connection conn, CustomsDeclaration d) throws SQLException {
        try (PreparedStatement delPay = conn.prepareStatement("DELETE FROM declaration_payments WHERE declaration_id = ?");
             PreparedStatement delItems = conn.prepareStatement("DELETE FROM declaration_items WHERE declaration_id = ?")) {
            delPay.setInt(1, d.getId());
            delPay.executeUpdate();
            delItems.setInt(1, d.getId());
            delItems.executeUpdate();
        }

        String itemSql = """
                INSERT INTO declaration_items (
                    declaration_id, item_number, product_id, tnved_code, description, origin_country_code,
                    quantity, unit_name, gross_weight_kg, net_weight_kg, invoice_value_currency,
                    commercial_doc_number, allocated_transport_byn, kts_adjustment_byn, customs_value_byn
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(itemSql)) {
            int num = 1;
            for (DeclarationItem item : d.getItems()) {
                item.setDeclarationId(d.getId());
                if (item.getItemNumber() <= 0) item.setItemNumber(num);
                ps.setInt(1, d.getId());
                ps.setInt(2, item.getItemNumber());
                if (item.getProductId() != null) ps.setInt(3, item.getProductId()); else ps.setNull(3, Types.INTEGER);
                ps.setString(4, item.getTnvedCode().trim());
                ps.setString(5, item.getDescription());
                ps.setString(6, item.getOriginCountryCode().trim().toUpperCase());
                ps.setBigDecimal(7, item.getQuantity());
                ps.setString(8, item.getUnitName());
                ps.setBigDecimal(9, item.getGrossWeightKg());
                ps.setBigDecimal(10, item.getNetWeightKg());
                ps.setBigDecimal(11, item.getInvoiceValueCurrency());
                ps.setString(12, item.getCommercialDocNumber());
                ps.setBigDecimal(13, item.getAllocatedTransportByn());
                ps.setBigDecimal(14, item.getKtsAdjustmentByn());
                ps.setBigDecimal(15, item.getCustomsValueByn());
                ps.addBatch();
                num++;
            }
            ps.executeBatch();
        }

        String paySql = """
                INSERT INTO declaration_payments (
                    declaration_id, item_number, payment_type_code, payment_name, tax_base, rate_description, amount_byn
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(paySql)) {
            for (AbstractCustomsPayment p : d.getPayments()) {
                ps.setInt(1, d.getId());
                if (p.getItemNumber() != null) ps.setInt(2, p.getItemNumber()); else ps.setNull(2, Types.INTEGER);
                ps.setString(3, p.getPaymentTypeCode());
                ps.setString(4, p.getPaymentName());
                ps.setBigDecimal(5, p.getTaxBase());
                ps.setString(6, p.getRateDescription());
                ps.setBigDecimal(7, p.getAmountByn());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertHistory(Connection conn, int declarationId, int userId,
                               DeclarationStatus oldStatus, DeclarationStatus newStatus, String comment) throws SQLException {
        String sql = "INSERT INTO declaration_status_history (declaration_id, changed_by_user_id, old_status, new_status, comment) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, declarationId);
            ps.setInt(2, userId);
            ps.setString(3, oldStatus != null ? oldStatus.name() : null);
            ps.setString(4, newStatus.name());
            ps.setString(5, comment);
            ps.executeUpdate();
        }
    }

    private String generateRegistrationNumber(String officeInfo, int id) {
        String officeCode = "06529";
        if (officeInfo != null && officeInfo.length() >= 5 && officeInfo.substring(0, 5).matches("\\d{5}")) {
            officeCode = officeInfo.substring(0, 5);
        }
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("ddMMyy"));
        return String.format("%s/%s/%07d", officeCode, datePart, id);
    }

    private List<DeclarationItem> loadItems(Connection conn, int declarationId) throws SQLException {
        String sql = "SELECT * FROM declaration_items WHERE declaration_id = ? ORDER BY item_number";
        List<DeclarationItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, declarationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DeclarationItem item = new DeclarationItem();
                    item.setDeclarationId(rs.getInt("declaration_id"));
                    item.setItemNumber(rs.getInt("item_number"));
                    int prodId = rs.getInt("product_id");
                    if (!rs.wasNull()) item.setProductId(prodId);
                    item.setTnvedCode(rs.getString("tnved_code").trim());
                    item.setDescription(rs.getString("description"));
                    item.setOriginCountryCode(rs.getString("origin_country_code").trim());
                    item.setQuantity(rs.getBigDecimal("quantity"));
                    item.setUnitName(rs.getString("unit_name"));
                    item.setGrossWeightKg(rs.getBigDecimal("gross_weight_kg"));
                    item.setNetWeightKg(rs.getBigDecimal("net_weight_kg"));
                    item.setInvoiceValueCurrency(rs.getBigDecimal("invoice_value_currency"));
                    item.setCommercialDocNumber(rs.getString("commercial_doc_number"));
                    item.setAllocatedTransportByn(rs.getBigDecimal("allocated_transport_byn"));
                    item.setKtsAdjustmentByn(rs.getBigDecimal("kts_adjustment_byn"));
                    item.setCustomsValueByn(rs.getBigDecimal("customs_value_byn"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private List<AbstractCustomsPayment> loadPayments(Connection conn, int declarationId) throws SQLException {
        String sql = "SELECT * FROM declaration_payments WHERE declaration_id = ? ORDER BY payment_type_code, item_number NULLS FIRST";
        List<AbstractCustomsPayment> payments = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, declarationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Integer itemNum = rs.getInt("item_number");
                    if (rs.wasNull()) itemNum = null;
                    payments.add(new GenericPaymentRecord(
                            rs.getInt("id"),
                            rs.getInt("declaration_id"),
                            itemNum,
                            rs.getString("payment_type_code").trim(),
                            rs.getString("payment_name"),
                            rs.getBigDecimal("tax_base"),
                            rs.getString("rate_description"),
                            rs.getBigDecimal("amount_byn")
                    ));
                }
            }
        }
        return payments;
    }

    private CustomsDeclaration mapHeader(ResultSet rs) throws SQLException {
        CustomsDeclaration d = new CustomsDeclaration();
        d.setId(rs.getInt("id"));
        d.setRegistrationNumber(rs.getString("registration_number"));
        d.setProcedureType(ProcedureType.valueOf(rs.getString("procedure_type")));
        d.setStatus(DeclarationStatus.valueOf(rs.getString("status")));
        d.setDeclarantId(rs.getInt("declarant_id"));
        d.setDeclarantName(rs.getString("declarant_name"));
        int inspId = rs.getInt("inspector_id");
        if (!rs.wasNull()) d.setInspectorId(inspId);
        d.setInspectorName(rs.getString("inspector_name"));
        d.setConsignorId(rs.getInt("consignor_id"));
        d.setConsignorName(rs.getString("consignor_name"));
        d.setConsigneeId(rs.getInt("consignee_id"));
        d.setConsigneeName(rs.getString("consignee_name"));
        d.setTradingCountryCode(rs.getString("trading_country_code").trim());
        d.setDispatchCountryCode(rs.getString("dispatch_country_code").trim());
        d.setDestinationCountryCode(rs.getString("destination_country_code").trim());
        d.setIncotermsCode(rs.getString("incoterms_code").trim());
        d.setTransportInfo(rs.getString("transport_info"));
        d.setCustomsOfficeCode(rs.getString("customs_office_code"));
        d.setTotalPackages(rs.getInt("total_packages"));
        d.setContractCurrencyCode(rs.getString("contract_currency_code").trim());
        d.setAppliedExchangeRate(rs.getBigDecimal("applied_exchange_rate"));
        d.setTransportCostsCurrency(rs.getBigDecimal("transport_costs_currency"));
        int escId = rs.getInt("escort_fee_rate_id");
        if (!rs.wasNull()) d.setEscortFeeRateId(escId);
        d.setEscortHours(rs.getInt("escort_hours"));
        d.setTotalInvoiceAmount(rs.getBigDecimal("total_invoice_amount"));
        d.setTotalCustomsValueByn(rs.getBigDecimal("total_customs_value_byn"));
        d.setTotalFeeByn(rs.getBigDecimal("total_fee_byn"));
        d.setTotalPaymentsByn(rs.getBigDecimal("total_payments_byn"));
        d.setInspectorComment(rs.getString("inspector_comment"));

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) d.setCreatedAt(created.toLocalDateTime());
        Timestamp submitted = rs.getTimestamp("submitted_at");
        if (submitted != null) d.setSubmittedAt(submitted.toLocalDateTime());
        Timestamp decided = rs.getTimestamp("decided_at");
        if (decided != null) d.setDecidedAt(decided.toLocalDateTime());
        return d;
    }
}