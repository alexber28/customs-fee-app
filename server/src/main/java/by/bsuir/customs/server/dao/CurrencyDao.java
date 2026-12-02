package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.model.Currency;
import by.bsuir.customs.server.db.DatabaseManager;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CurrencyDao {

    public List<Currency> findAll() throws SQLException {
        String sql = "SELECT code, numeric_code, name, scale, rate_to_byn, updated_at FROM currencies ORDER BY code";
        List<Currency> result = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        }
        return result;
    }

    public Optional<Currency> findByCode(String code) throws SQLException {
        String sql = "SELECT code, numeric_code, name, scale, rate_to_byn, updated_at FROM currencies WHERE code = ?";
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

    public void updateRate(String code, BigDecimal newRateToByn) throws SQLException {
        String sql = "UPDATE currencies SET rate_to_byn = ?, updated_at = CURRENT_TIMESTAMP WHERE code = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, newRateToByn);
            ps.setString(2, code);
            ps.executeUpdate();
        }
    }

    private Currency mapRow(ResultSet rs) throws SQLException {
        Currency c = new Currency(
                rs.getString("code").trim(),
                rs.getString("numeric_code").trim(),
                rs.getString("name"),
                rs.getInt("scale"),
                rs.getBigDecimal("rate_to_byn")
        );
        Timestamp ts = rs.getTimestamp("updated_at");
        if (ts != null) {
            c.setUpdatedAt(ts.toLocalDateTime());
        }
        return c;
    }
}