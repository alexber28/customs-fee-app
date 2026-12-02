package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.enums.DutyRateType;
import by.bsuir.customs.common.model.TnvedCode;
import by.bsuir.customs.server.db.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TnvedCodeDao {

    public List<TnvedCode> findAll() throws SQLException {
        String sql = "SELECT code, name, fee_rate_id, duty_rate_type, import_duty_percent, " +
                "import_duty_specific_eur, export_duty_percent, excise_rate_byn, vat_rate_percent " +
                "FROM tnved_codes ORDER BY code";
        List<TnvedCode> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<TnvedCode> findByCode(String code) throws SQLException {
        String sql = "SELECT code, name, fee_rate_id, duty_rate_type, import_duty_percent, " +
                "import_duty_specific_eur, export_duty_percent, excise_rate_byn, vat_rate_percent " +
                "FROM tnved_codes WHERE code = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    private TnvedCode mapRow(ResultSet rs) throws SQLException {
        TnvedCode t = new TnvedCode();
        t.setCode(rs.getString("code").trim());
        t.setName(rs.getString("name"));
        t.setFeeRateId(rs.getInt("fee_rate_id"));
        t.setDutyRateType(DutyRateType.valueOf(rs.getString("duty_rate_type")));
        t.setImportDutyPercent(rs.getBigDecimal("import_duty_percent"));
        t.setImportDutySpecificEur(rs.getBigDecimal("import_duty_specific_eur"));
        t.setExportDutyPercent(rs.getBigDecimal("export_duty_percent"));
        t.setExciseRateByn(rs.getBigDecimal("excise_rate_byn"));
        t.setVatRatePercent(rs.getBigDecimal("vat_rate_percent"));
        return t;
    }
}