package ru.course.lance.dao;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private final String url;

    public DatabaseManager(Path dbFile) {
        this.url = "jdbc:sqlite:" + dbFile.toAbsolutePath();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    public void initTables() {
        String createUsers = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                passwordHash TEXT NOT NULL,
                salt TEXT NOT NULL,
                rawPassword TEXT,
                role TEXT NOT NULL,
                createdAt TEXT NOT NULL
            );
        """;

        String createCalcs = """
            CREATE TABLE IF NOT EXISTS calculations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                userId INTEGER NOT NULL,
                createdAt TEXT NOT NULL,
                qTotal REAL, p0 REAL, p1 REAL, t0 REAL, mu REAL, nNozzles INTEGER, angleDeg REAL,
                dKr REAL, dExit REAL, lDiv REAL, lConv REAL,
                FOREIGN KEY(userId) REFERENCES users(id)
            );
        """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createUsers);
            stmt.execute(createCalcs);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка инициализации БД", e);
        }
    }
}