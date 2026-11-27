package ru.course.lance.dao;

import ru.course.lance.model.CalculationRecord;
import ru.course.lance.model.LanceInput;
import ru.course.lance.model.LavalResult;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class CalculationRepository {
    private final DatabaseManager db;

    public CalculationRepository(DatabaseManager db) {
        this.db = db;
    }

    public void save(long userId, LanceInput in, LavalResult res) {
        String sql = """
            INSERT INTO calculations(userId, createdAt, qTotal, p0, p1, t0, mu, nNozzles, angleDeg, dKr, dExit, lDiv, lConv) 
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection conn = db.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, userId);
            pstmt.setString(2, LocalDateTime.now().toString());
            pstmt.setDouble(3, in.qTotalNm3Min());
            pstmt.setDouble(4, in.p0Pa());
            pstmt.setDouble(5, in.p1Pa());
            pstmt.setDouble(6, in.t0K());
            pstmt.setDouble(7, in.mu());
            pstmt.setInt(8, in.nNozzles());
            pstmt.setDouble(9, in.angleDeg());
            pstmt.setDouble(10, res.dKrMm());
            pstmt.setDouble(11, res.dExitMm());
            pstmt.setDouble(12, res.lDivMm());
            pstmt.setDouble(13, res.lConvMm());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при сохранении расчета", e);
        }
    }

    public List<CalculationRecord> findAll() {
        List<CalculationRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM calculations ORDER BY id ASC";
        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                LanceInput in = new LanceInput(
                        rs.getDouble("qTotal"), rs.getDouble("p0"), rs.getDouble("p1"),
                        rs.getDouble("t0"), rs.getDouble("mu"), rs.getInt("nNozzles"),
                        rs.getDouble("angleDeg"), 50);
                LavalResult res = new LavalResult(0.528, true, 0, 0,
                        rs.getDouble("dKr"), 0, rs.getDouble("dExit"),
                        rs.getDouble("lDiv"), rs.getDouble("lConv"));

                list.add(new CalculationRecord(
                        rs.getLong("id"), rs.getLong("userId"),
                        LocalDateTime.parse(rs.getString("createdAt")), in, res
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public long count() {
        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM calculations")) {
            if (rs.next()) return rs.getLong(1);
        } catch (SQLException ignored) {}
        return 0;
    }

    public void seedIfNeeded(long userId, int minRecords) {
        long current = count();
        if (current >= minRecords) return;

        String sql = """
            INSERT INTO calculations(userId, createdAt, qTotal, p0, p1, t0, mu, nNozzles, angleDeg, dKr, dExit, lDiv, lConv) 
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        java.util.Random rnd = new java.util.Random(42);
        try (Connection conn = db.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (long i = current; i < minRecords; i++) {
                pstmt.setLong(1, userId);
                pstmt.setString(2, LocalDateTime.now().toString());
                pstmt.setDouble(3, 500 + rnd.nextInt(200));
                pstmt.setDouble(4, 800_000 + rnd.nextInt(400_000));
                pstmt.setDouble(5, 50_000 + rnd.nextInt(100_000));
                pstmt.setDouble(6, 300);
                pstmt.setDouble(7, 0.95);
                pstmt.setInt(8, 4);
                pstmt.setDouble(9, 15);

                double dKr = 8 + rnd.nextDouble() * 4;
                double dExit = dKr * (1.8 + rnd.nextDouble() * 0.4);
                pstmt.setDouble(10, dKr);
                pstmt.setDouble(11, dExit);
                pstmt.setDouble(12, (dExit - dKr) * 5);
                pstmt.setDouble(13, dKr * 3);
                pstmt.addBatch();
            }
            pstmt.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // SQL DELETE - удаление записи по ID
    public void deleteById(long id) {
        String sql = "DELETE FROM calculations WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при удалении", e);
        }
    }

    // SQL SELECT с условием (фильтрация) - поиск расчетов с расходом больше заданного
    public List<CalculationRecord> findByMinFlow(double minFlow) {
        List<CalculationRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM calculations WHERE qTotal >= ? ORDER BY qTotal DESC";
        try (Connection conn = db.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, minFlow);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(mapRecord(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // Вспомогательный метод, чтобы не дублировать код
    private CalculationRecord mapRecord(ResultSet rs) throws SQLException {
        LanceInput in = new LanceInput(
                rs.getDouble("qTotal"), rs.getDouble("p0"), rs.getDouble("p1"),
                rs.getDouble("t0"), rs.getDouble("mu"), rs.getInt("nNozzles"),
                rs.getDouble("angleDeg"), 50);
        LavalResult res = new LavalResult(0.528, true, 0, 0,
                rs.getDouble("dKr"), 0, rs.getDouble("dExit"),
                rs.getDouble("lDiv"), rs.getDouble("lConv"));
        return new CalculationRecord(
                rs.getLong("id"), rs.getLong("userId"),
                LocalDateTime.parse(rs.getString("createdAt")), in, res
        );
    }
}