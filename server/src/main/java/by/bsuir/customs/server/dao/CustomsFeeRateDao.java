package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.enums.FeeUnitType;
import by.bsuir.customs.common.model.CustomsFeeRate;
import by.bsuir.customs.server.db.DatabaseManager;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomsFeeRateDao {

    public List<CustomsFeeRate> findAll() throws SQLException {
        String sql = "SELECT id, fee_code, payment_type_code, description, rate_byn, unit_type, updated_at " +
                "FROM customs_fee_rates ORDER BY id";
        List<CustomsFeeRate> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<CustomsFeeRate> findById(int id) throws SQLException {
        String sql = "SELECT id, fee_code, payment_type_code, description, rate_byn, unit_type, updated_at " +
                "FROM customs_fee_rates WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void updateRateByn(int id, BigDecimal newRateByn) throws SQLException {
        String sql = "UPDATE customs_fee_rates SET rate_byn = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, newRateByn);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private CustomsFeeRate mapRow(ResultSet rs) throws SQLException {
        CustomsFeeRate rate = new CustomsFeeRate(
                rs.getInt("id"),
                rs.getString("fee_code"),
                rs.getString("payment_type_code").trim(),
                rs.getString("description"),
                rs.getBigDecimal("rate_byn"),
                FeeUnitType.valueOf(rs.getString("unit_type"))
        );
        Timestamp ts = rs.getTimestamp("updated_at");
        if (ts != null) {
            rate.setUpdatedAt(ts.toLocalDateTime());
        }
        return rate;
    }
}