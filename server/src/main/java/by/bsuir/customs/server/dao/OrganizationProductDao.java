package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.model.OrganizationProduct;
import by.bsuir.customs.server.db.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrganizationProductDao {

    public List<OrganizationProduct> findAll() throws SQLException {
        String sql = "SELECT id, sku_article, commercial_name, tnved_code, origin_country_code, " +
                "unit_name, default_gross_weight_kg, default_net_weight_kg, default_unit_price, default_currency_code " +
                "FROM organization_products ORDER BY sku_article";
        List<OrganizationProduct> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public OrganizationProduct save(OrganizationProduct p) throws SQLException {
        if (p.getId() == null) {
            String sql = "INSERT INTO organization_products (sku_article, commercial_name, tnved_code, origin_country_code, " +
                    "unit_name, default_gross_weight_kg, default_net_weight_kg, default_unit_price, default_currency_code) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                fillStatement(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        p.setId(rs.getInt(1));
                    }
                }
            }
        } else {
            String sql = "UPDATE organization_products SET sku_article = ?, commercial_name = ?, tnved_code = ?, " +
                    "origin_country_code = ?, unit_name = ?, default_gross_weight_kg = ?, default_net_weight_kg = ?, " +
                    "default_unit_price = ?, default_currency_code = ? WHERE id = ?";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                fillStatement(ps, p);
                ps.setInt(10, p.getId());
                ps.executeUpdate();
            }
        }
        return p;
    }

    public void deleteById(int id) throws SQLException {
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM organization_products WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void fillStatement(PreparedStatement ps, OrganizationProduct p) throws SQLException {
        ps.setString(1, p.getSkuArticle().trim());
        ps.setString(2, p.getCommercialName().trim());
        ps.setString(3, p.getTnvedCode().trim());
        ps.setString(4, p.getOriginCountryCode().trim().toUpperCase());
        ps.setString(5, p.getUnitName().trim());
        ps.setBigDecimal(6, p.getDefaultGrossWeightKg());
        ps.setBigDecimal(7, p.getDefaultNetWeightKg());
        ps.setBigDecimal(8, p.getDefaultUnitPrice());
        ps.setString(9, p.getDefaultCurrencyCode().trim().toUpperCase());
    }

    private OrganizationProduct mapRow(ResultSet rs) throws SQLException {
        OrganizationProduct p = new OrganizationProduct();
        p.setId(rs.getInt("id"));
        p.setSkuArticle(rs.getString("sku_article"));
        p.setCommercialName(rs.getString("commercial_name"));
        p.setTnvedCode(rs.getString("tnved_code").trim());
        p.setOriginCountryCode(rs.getString("origin_country_code").trim());
        p.setUnitName(rs.getString("unit_name"));
        p.setDefaultGrossWeightKg(rs.getBigDecimal("default_gross_weight_kg"));
        p.setDefaultNetWeightKg(rs.getBigDecimal("default_net_weight_kg"));
        p.setDefaultUnitPrice(rs.getBigDecimal("default_unit_price"));
        p.setDefaultCurrencyCode(rs.getString("default_currency_code").trim());
        return p;
    }
}