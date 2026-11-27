package ru.course.lance.dao;

import ru.course.lance.model.User;
import ru.course.lance.util.PasswordHasher;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class UserRepository {
    private final DatabaseManager db;

    public UserRepository(DatabaseManager db) {
        this.db = db;
    }

    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new User(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("passwordHash"),
                        rs.getString("salt"),
                        rs.getString("rawPassword"),
                        User.Role.valueOf(rs.getString("role")),
                        LocalDateTime.parse(rs.getString("createdAt"))
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return Optional.of(new User(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("passwordHash"),
                        rs.getString("salt"),
                        rs.getString("rawPassword"), // <-- Читаем сырой пароль
                        User.Role.valueOf(rs.getString("role")),
                        LocalDateTime.parse(rs.getString("createdAt"))
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return Optional.empty();
    }

    public User register(String username, String rawPassword) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Имя пустое");
        if (rawPassword == null || rawPassword.length() < 6) throw new IllegalArgumentException("Пароль короткий");
        if (findByUsername(username).isPresent()) throw new IllegalArgumentException("Пользователь уже существует");

        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash(rawPassword, salt);

        // Определяем роль: если в таблице 0 записей, то первый юзер = ADMIN
        String role = "ADMIN";
        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) > 0) role = "USER";
        } catch (SQLException ignored) {}

        // ... начало метода register
        String sql = "INSERT INTO users(username, passwordHash, salt, rawPassword, role, createdAt) VALUES(?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, username);
            pstmt.setString(2, hash);
            pstmt.setString(3, salt);
            pstmt.setString(4, rawPassword); // <-- Сохраняем сырой пароль
            pstmt.setString(5, role);
            pstmt.setString(6, LocalDateTime.now().toString());
            pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return new User(rs.getLong(1), username, hash, salt, rawPassword, User.Role.valueOf(role), LocalDateTime.now());
            }
        }

        catch (SQLException e) {
            throw new RuntimeException("Ошибка БД", e);
        }
        throw new RuntimeException("Не удалось создать пользователя");
    }

    public boolean authenticate(String username, String rawPassword) {
        return findByUsername(username)
                .map(u -> PasswordHasher.verify(rawPassword, u.salt(), u.passwordHash()))
                .orElse(false);
    }
}