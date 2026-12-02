package by.bsuir.customs.server.dao;

import by.bsuir.customs.common.enums.Role;
import by.bsuir.customs.common.model.User;
import by.bsuir.customs.server.db.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, password_hash, full_name, role, position_title, is_active, created_at " +
                "FROM users WHERE username = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<User> findById(int id) throws SQLException {
        String sql = "SELECT id, username, password_hash, full_name, role, position_title, is_active, created_at " +
                "FROM users WHERE id = ?";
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

    public List<User> findAll() throws SQLException {
        String sql = "SELECT id, username, password_hash, full_name, role, position_title, is_active, created_at " +
                "FROM users ORDER BY id";
        List<User> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                User user = mapRow(rs);
                user.setPasswordHash(null); // Не передаём хэш пароля в UI клиента
                list.add(user);
            }
        }
        return list;
    }

    public User save(User user, String newPasswordHashOrNull) throws SQLException {
        if (user.getId() == null) {
            String sql = "INSERT INTO users (username, password_hash, full_name, role, position_title, is_active) " +
                    "VALUES (?, ?, ?, ?, ?, ?) RETURNING id, created_at";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getUsername());
                ps.setString(2, newPasswordHashOrNull);
                ps.setString(3, user.getFullName());
                ps.setString(4, user.getRole().name());
                ps.setString(5, user.getPositionTitle());
                ps.setBoolean(6, user.isActive());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        user.setId(rs.getInt("id"));
                        user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                }
            }
        } else {
            boolean updatePassword = newPasswordHashOrNull != null && !newPasswordHashOrNull.isBlank();
            String sql = updatePassword
                    ? "UPDATE users SET username = ?, full_name = ?, role = ?, position_title = ?, is_active = ?, password_hash = ? WHERE id = ?"
                    : "UPDATE users SET username = ?, full_name = ?, role = ?, position_title = ?, is_active = ? WHERE id = ?";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getFullName());
                ps.setString(3, user.getRole().name());
                ps.setString(4, user.getPositionTitle());
                ps.setBoolean(5, user.isActive());
                if (updatePassword) {
                    ps.setString(6, newPasswordHashOrNull);
                    ps.setInt(7, user.getId());
                } else {
                    ps.setInt(6, user.getId());
                }
                ps.executeUpdate();
            }
        }
        user.setPasswordHash(null);
        return user;
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setPositionTitle(rs.getString("position_title"));
        u.setActive(rs.getBoolean("is_active"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            u.setCreatedAt(ts.toLocalDateTime());
        }
        return u;
    }
}