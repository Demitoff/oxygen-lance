package ru.course.lance;

import com.formdev.flatlaf.FlatLightLaf; // Импорт должен быть здесь!
import ru.course.lance.dao.CalculationRepository;
import ru.course.lance.dao.DatabaseManager;
import ru.course.lance.dao.UserRepository;
import ru.course.lance.ui.LoginFrame;

import javax.swing.*;
import java.nio.file.*;

public class App {
    public static void main(String[] args) throws Exception {
        Path dataDir = Paths.get(System.getProperty("user.home"), ".oxygen-lance");
        Files.createDirectories(dataDir);

        Path dbFile = dataDir.resolve("app.db");
        DatabaseManager dbManager = new DatabaseManager(dbFile);
        dbManager.initTables();

        UserRepository users = new UserRepository(dbManager);
        CalculationRepository calcs = new CalculationRepository(dbManager);

        if (users.findByUsername("admin").isEmpty()) {
            users.register("admin", "admin123");
        }

        long adminId = users.findByUsername("admin").orElseThrow().id();
        calcs.seedIfNeeded(adminId, 100);

        SwingUtilities.invokeLater(() -> {
            try {
                // Включаем современную тему
                FlatLightLaf.setup();
            } catch (Exception ignored) {}
            new LoginFrame(users, calcs).setVisible(true);
        });
    }
}