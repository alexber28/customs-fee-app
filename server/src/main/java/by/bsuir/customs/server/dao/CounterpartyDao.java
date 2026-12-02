package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.model.Counterparty;
import by.bsuir.customs.server.db.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CounterpartyDao {

    public List<Counterparty> findAll() throws SQLException {
        String sql = "SELECT id, tax_id, name, country_code, address, is_resident_by FROM counterparties ORDER BY name";
        List<Counterparty> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<Counterparty> findById(int id) throws SQLException {
        String sql = "SELECT id, tax_id, name, country_code, address, is_resident_by FROM counterparties WHERE id = ?";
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

    public Counterparty save(Counterparty cp) throws SQLException {
        if (cp.getId() == null) {
            String sql = "INSERT INTO counterparties (tax_id, name, country_code, address, is_resident_by) " +
                    "VALUES (?, ?, ?, ?, ?) RETURNING id";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cp.getTaxId().trim());
                ps.setString(2, cp.getName().trim());
                ps.setString(3, cp.getCountryCode().trim().toUpperCase());
                ps.setString(4, cp.getAddress().trim());
                ps.setBoolean(5, cp.isResidentBy());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        cp.setId(rs.getInt(1));
                    }
                }
            }
        } else {
            String sql = "UPDATE counterparties SET tax_id = ?, name = ?, country_code = ?, address = ?, is_resident_by = ? WHERE id = ?";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cp.getTaxId().trim());
                ps.setString(2, cp.getName().trim());
                ps.setString(3, cp.getCountryCode().trim().toUpperCase());
                ps.setString(4, cp.getAddress().trim());
                ps.setBoolean(5, cp.isResidentBy());
                ps.setInt(6, cp.getId());
                ps.executeUpdate();
            }
        }
        return cp;
    }

    public void deleteById(int id) throws SQLException {
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM counterparties WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Counterparty mapRow(ResultSet rs) throws SQLException {
        return new Counterparty(
                rs.getInt("id"),
                rs.getString("tax_id"),
                rs.getString("name"),
                rs.getString("country_code").trim(),
                rs.getString("address"),
                rs.getBoolean("is_resident_by")
        );
    }
}