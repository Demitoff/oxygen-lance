package ru.course.lance.ui;

import ru.course.lance.dao.CalculationRepository;
import ru.course.lance.dao.UserRepository;
import ru.course.lance.model.CalculationRecord;
import ru.course.lance.model.LanceInput;
import ru.course.lance.model.LavalResult;
import ru.course.lance.model.User;
import ru.course.lance.service.LanceCalculationService;
import ru.course.lance.service.PdfExportService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.Path2D;
import java.io.*;
import java.util.List;
import java.util.Random;

public class MainFrame extends JFrame {
    private final UserRepository users;
    private final CalculationRepository calcs;
    private final User currentUser;
    private final LanceCalculationService calcService = new LanceCalculationService();
    private final PdfExportService pdfService = new PdfExportService();

    private JTextField qField, p0Field, p1Field, t0Field, muField, nField, angleField, dInletField;
    private JComboBox<String> materialCombo;
    private JRadioButton criticalRadio, normalRadio;
    private JCheckBox saveToDbCheck;

    private JTextArea resultArea;
    private DiagramPanel diagramPanel;
    private JTable historyTable;
    private DefaultTableModel tableModel;
    private JTextField searchField;

    private LanceInput lastInput;
    private LavalResult lastResult;

    public MainFrame(UserRepository users, CalculationRepository calcs, User currentUser) {
        super("Расчёт кислородной фурмы — " + currentUser.username());
        this.users = users;
        this.calcs = calcs;
        this.currentUser = currentUser;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 800);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Исходные данные", createInputPanel());
        tabs.addTab("Результаты", createResultPanel());
        tabs.addTab("Диаграммы", createDiagramPanel());
        tabs.addTab("Расчёты (БД)", createHistoryPanel());
        tabs.addTab("Справка", createHelpPanel()); // НОВАЯ ВКЛАДКА

        if (currentUser.role() == User.Role.ADMIN) {
            tabs.addTab("🔒 Безопасность", createAdminPanel());
        }

        add(tabs, BorderLayout.CENTER);
        loadHistoryData();
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel form = new JPanel(new GridLayout(10, 2, 10, 10));

        qField = new JTextField("600");
        p0Field = new JTextField("1000000");
        p1Field = new JTextField("100000");
        t0Field = new JTextField("300");
        muField = new JTextField("0.95");
        nField = new JTextField("4");
        angleField = new JTextField("15");
        dInletField = new JTextField("50");

        materialCombo = new JComboBox<>(new String[]{"Медь (стандарт)", "Сталь", "Композит"});
        criticalRadio = new JRadioButton("Критический", true);
        normalRadio = new JRadioButton("Докритический");
        ButtonGroup group = new ButtonGroup();
        group.add(criticalRadio);
        group.add(normalRadio);
        JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        radioPanel.add(criticalRadio);
        radioPanel.add(normalRadio);

        saveToDbCheck = new JCheckBox("Автоматически сохранять в БД", true);

        form.add(new JLabel("Материал фурмы:")); form.add(materialCombo);
        form.add(new JLabel("Режим истечения:")); form.add(radioPanel);
        form.add(new JLabel("Общий расход кислорода (нм³/мин):")); form.add(qField);
        form.add(new JLabel("Давление перед соплом P0 (Па):")); form.add(p0Field);
        form.add(new JLabel("Противодавление P1 (Па):")); form.add(p1Field);
        form.add(new JLabel("Температура T0 (К):")); form.add(t0Field);
        form.add(new JLabel("Коэфф. расхода (μ):")); form.add(muField);
        form.add(new JLabel("Число сопел (n):")); form.add(nField);
        form.add(new JLabel("Угол наклона (град):")); form.add(angleField);
        form.add(new JLabel("Диаметр входного сечения (мм):")); form.add(dInletField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        JButton calcBtn = new JButton("🚀 Рассчитать");
        JButton genBtn = new JButton("🎲 Сгенерировать");
        JButton importBtn = new JButton("📁 Загрузить из файла"); // Кнопка импорта
        JButton clearBtn = new JButton("Очистить");

        calcBtn.setFont(new Font("Arial", Font.BOLD, 14));

        calcBtn.addActionListener(e -> performCalculation());
        genBtn.addActionListener(e -> generateRandomData());
        importBtn.addActionListener(e -> importFromFile());
        clearBtn.addActionListener(e -> clearFields());

        buttons.add(saveToDbCheck);
        buttons.add(calcBtn);
        buttons.add(genBtn);
        buttons.add(importBtn);
        buttons.add(clearBtn);

        panel.add(form, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createResultPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        resultArea = new JTextArea();
        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 16));
        resultArea.setText("Здесь появятся результаты расчёта...");

        JButton exportPdfBtn = new JButton("📄 Экспорт в PDF");
        exportPdfBtn.setFont(new Font("Arial", Font.BOLD, 14));
        exportPdfBtn.setBackground(new Color(255, 200, 200));
        exportPdfBtn.addActionListener(e -> exportPdf());

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.add(exportPdfBtn);

        panel.add(new JScrollPane(resultArea), BorderLayout.CENTER);
        panel.add(bottomPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createDiagramPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        diagramPanel = new DiagramPanel();
        panel.add(diagramPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Панель поиска и удаления
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchField = new JTextField(10);
        JButton searchBtn = new JButton("🔍 Поиск (Q >)");
        JButton resetBtn = new JButton("Сброс");
        JButton deleteBtn = new JButton("❌ Удалить выбранное");
        JButton exportCsvBtn = new JButton("Экспорт в CSV");

        searchBtn.addActionListener(e -> searchData());
        resetBtn.addActionListener(e -> loadHistoryData());
        deleteBtn.addActionListener(e -> deleteSelectedRecord());
        exportCsvBtn.addActionListener(e -> exportToCsv());

        topPanel.add(new JLabel("Фильтр по расходу:"));
        topPanel.add(searchField);
        topPanel.add(searchBtn);
        topPanel.add(resetBtn);
        topPanel.add(deleteBtn);
        topPanel.add(exportCsvBtn);

        String[] columns = {"ID", "Дата", "Пользователь", "Q (нм³/мин)", "P0 (Па)", "P1 (Па)", "d_кр (мм)", "d_вых (мм)"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        historyTable = new JTable(tableModel);
        historyTable.setRowHeight(25);

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        return panel;
    }

    private JPanel createHelpPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JEditorPane helpText = new JEditorPane();
        helpText.setEditable(false);
        helpText.setContentType("text/html");
        helpText.setText("""
            <html>
            <head><style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h1 { color: #2c3e50; }
                h2 { color: #34495e; border-bottom: 1px solid #ccc; }
                .formula { background: #f4f4f4; padding: 10px; font-family: monospace; font-size: 14px; }
            </style></head>
            <body>
                <h1>Справочная система</h1>
                <h2>1. Витрина оборудования: Сопло Лаваля</h2>
                <p>Сопло Лаваля — газодинамический расширяющийся канал, предназначенный для разгона газа до сверхзвуковых скоростей. В кислородных фурмах используется для подачи кислорода в конвертер.</p>
                <p><b>Составные части:</b></p>
                <ul>
                    <li><b>Конфузор</b> — сужающаяся часть, где газ ускоряется до скорости звука.</li>
                    <li><b>Горловина (критическое сечение)</b> — самое узкое место, скорость газа равна скорости звука (M=1).</li>
                    <li><b>Диффузор</b> — расширяющаяся часть, где газ разгоняется до сверхзвуковых скоростей (M > 1).</li>
                </ul>

                <h2>2. Алгоритм и формулы расчёта</h2>
                <p><b>Шаг 1.</b> Определение критического отношения давлений (βкр):</p>
                <div class="formula">βкр = (2 / (k + 1)) ^ (k / (k - 1))</div>
                <p>где k = 1.4 — показатель адиабаты для кислорода.</p>

                <p><b>Шаг 2.</b> Проверка режима истечения:</p>
                <ul>
                    <li>Если P1 / P0 <= βкр — режим критический (сопло работает как сверхзвуковое).</li>
                    <li>Если P1 / P0 > βкр — режим докритический.</li>
                </ul>

                <p><b>Шаг 3.</b> Расчёт площади критического сечения (Fкр):</p>
                <div class="formula">Fкр = G1 / (μ * (P0 / √T0) * √(k/R) * ((2/(k+1)) ^ ((k+1)/(2(k-1)))))</div>
                <p>где G1 — массовый расход на 1 сопло, μ — коэффициент расхода, R — газовая постоянная.</p>

                <p><b>Шаг 4.</b> Диаметр критического сечения (dкр):</p>
                <div class="formula">dкр = √(4 * Fкр / π)</div>

                <p><b>Шаг 5.</b> Расчёт диаметра выходного сечения (dвых):</p>
                <p>Используется газодинамическая функция отношения площадей в зависимости от числа Маха на выходе.</p>
            </body>
            </html>
        """);
        helpText.setCaretPosition(0); // Прокрутить вверх
        panel.add(new JScrollPane(helpText), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAdminPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel infoLabel = new JLabel("<html><b>Внимание!</b> В реальных проектах хранить пароли в открытом виде <b>ЗАПРЕЩЕНО</b>.<br>Здесь пароль выведен только для демонстрации работы алгоритма шифрования PBKDF2.</html>");
        infoLabel.setForeground(Color.RED);
        panel.add(infoLabel, BorderLayout.NORTH);

        String[] columns = {"ID", "Логин", "Пароль (открытый)", "Хеш в БД (PBKDF2)", "Соль (Salt)", "Роль"};
        DefaultTableModel adminModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable adminTable = new JTable(adminModel);
        adminTable.setRowHeight(25);
        adminTable.getColumnModel().getColumn(3).setPreferredWidth(200);
        adminTable.getColumnModel().getColumn(4).setPreferredWidth(150);

        try {
            List<User> allUsers = users.findAll();
            for (User u : allUsers) {
                adminModel.addRow(new Object[]{
                        u.id(), u.username(), u.rawPassword(), u.passwordHash(), u.salt(), u.role()
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        panel.add(new JScrollPane(adminTable), BorderLayout.CENTER);
        return panel;
    }

    // --- ЛОГИКА ---

    private void performCalculation() {
        try {
            double q = Double.parseDouble(qField.getText().trim());
            double p0 = Double.parseDouble(p0Field.getText().trim());
            double p1 = Double.parseDouble(p1Field.getText().trim());
            double t0 = Double.parseDouble(t0Field.getText().trim());
            double mu = Double.parseDouble(muField.getText().trim());
            int n = Integer.parseInt(nField.getText().trim());
            double angle = Double.parseDouble(angleField.getText().trim());
            double dInlet = Double.parseDouble(dInletField.getText().trim());

            if (normalRadio.isSelected() && p1 < p0 * 0.528) p1 = p0 * 0.6;

            LanceInput input = new LanceInput(q, p0, p1, t0, mu, n, angle, dInlet);
            LavalResult result = calcService.calculate(input);

            this.lastInput = input;
            this.lastResult = result;

            if (saveToDbCheck.isSelected()) {
                calcs.save(currentUser.id(), input, result);
                loadHistoryData();
            }

            StringBuilder sb = new StringBuilder();
            sb.append("=== РЕЗУЛЬТАТЫ РАСЧЁТА ===\n\n");
            sb.append(String.format("Материал фурмы: %s\n", materialCombo.getSelectedItem()));
            sb.append(String.format("Критическое отношение давлений (βкр): %.4f\n", result.betaKr()));
            sb.append(String.format("Критический режим истечения: %s\n\n", result.criticalMode() ? "ДА" : "НЕТ"));
            sb.append(String.format("Общий массовый расход: %.3f кг/с\n", result.gTotalKgS()));
            sb.append(String.format("Расход на одно сопло: %.3f кг/с\n\n", result.gPerNozzleKgS()));
            sb.append(String.format("Диаметр критического сечения (dкр): %.2f мм\n", result.dKrMm()));
            sb.append(String.format("Число Маха на выходе (M): %.2f\n", result.machExit()));
            sb.append(String.format("Диаметр выходного сечения (dвых): %.2f мм\n\n", result.dExitMm()));
            sb.append(String.format("Длина диффузора (Lдиф): %.2f мм\n", result.lDivMm()));
            sb.append(String.format("Длина конфузора (Lконф): %.2f мм\n", result.lConvMm()));

            resultArea.setText(sb.toString());
            diagramPanel.setData(input, result);

            JTabbedPane tabs = (JTabbedPane) getContentPane().getComponent(0);
            tabs.setSelectedIndex(1);

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ошибка формата чисел. Используйте точку для дробей.", "Ошибка", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка валидации", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Загрузка из файла (Импорт)
    private void importFromFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Выберите файл с данными (CSV)");
        int result = fileChooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line = br.readLine();
                if (line != null) {
                    String[] parts = line.split("[,;]"); // Поддержка запятой и точки с запятой
                    if (parts.length >= 8) {
                        qField.setText(parts[0].trim());
                        p0Field.setText(parts[1].trim());
                        p1Field.setText(parts[2].trim());
                        t0Field.setText(parts[3].trim());
                        muField.setText(parts[4].trim());
                        nField.setText(parts[5].trim());
                        angleField.setText(parts[6].trim());
                        dInletField.setText(parts[7].trim());
                        JOptionPane.showMessageDialog(this, "Данные успешно загружены из файла!", "Успех", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this, "Неверный формат файла. Ожидается 8 чисел через запятую.", "Ошибка", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка чтения файла: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Экспорт в CSV
    private void exportToCsv() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Экспорт в CSV");
        fileChooser.setSelectedFile(new File("Отчет.csv"));
        int userSelection = fileChooser.showSaveDialog(this);

        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(fileToSave)) {
                writer.println("ID;Дата;Пользователь;Расход;P0;P1;d_кр;d_вых");
                for (int i = 0; i < tableModel.getRowCount(); i++) {
                    for (int j = 0; j < tableModel.getColumnCount(); j++) {
                        writer.print(tableModel.getValueAt(i, j));
                        if (j < tableModel.getColumnCount() - 1) writer.print(";");
                    }
                    writer.println();
                }
                JOptionPane.showMessageDialog(this, "CSV файл успешно сохранен!", "Успех", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка сохранения: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelectedRecord() {
        int selectedRow = historyTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Выберите строку для удаления!", "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Вы уверены, что хотите удалить эту запись?", "Подтверждение", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            long id = Long.parseLong(tableModel.getValueAt(selectedRow, 0).toString());
            calcs.deleteById(id);
            loadHistoryData();
        }
    }

    private void searchData() {
        try {
            double minQ = Double.parseDouble(searchField.getText().trim());
            tableModel.setRowCount(0);
            List<CalculationRecord> records = calcs.findByMinFlow(minQ);
            for (CalculationRecord rec : records) {
                Object[] row = {
                        rec.id(), rec.createdAt().toString().replace("T", " ").substring(0, 19),
                        rec.userId() == 1 ? "admin" : "user" + rec.userId(),
                        String.format("%.1f", rec.input().qTotalNm3Min()), String.format("%.0f", rec.input().p0Pa()),
                        String.format("%.0f", rec.input().p1Pa()), String.format("%.2f", rec.result().dKrMm()),
                        String.format("%.2f", rec.result().dExitMm())
                };
                tableModel.addRow(row);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Введите число для поиска", "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportPdf() {
        if (lastInput == null || lastResult == null) {
            JOptionPane.showMessageDialog(this, "Сначала выполните расчет!", "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int w = 900; int h = 400;
        diagramPanel.setSize(w, h); diagramPanel.doLayout();
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(Color.WHITE); g2.fillRect(0, 0, w, h);
        diagramPanel.paint(g2);
        g2.dispose();

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Сохранить отчет в PDF");
        fileChooser.setSelectedFile(new File("Расчет_фурмы.pdf"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            try {
                pdfService.exportToPdf(fileToSave.getAbsolutePath(), lastInput, lastResult, img);
                JOptionPane.showMessageDialog(this, "PDF успешно сохранен!", "Успех", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Ошибка при сохранении PDF: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadHistoryData() {
        try {
            tableModel.setRowCount(0);
            List<CalculationRecord> records = calcs.findAll();
            for (int i = records.size() - 1; i >= 0; i--) {
                CalculationRecord rec = records.get(i);
                Object[] row = {
                        rec.id(), rec.createdAt().toString().replace("T", " ").substring(0, 19),
                        rec.userId() == 1 ? "admin" : "user" + rec.userId(),
                        String.format("%.1f", rec.input().qTotalNm3Min()), String.format("%.0f", rec.input().p0Pa()),
                        String.format("%.0f", rec.input().p1Pa()), String.format("%.2f", rec.result().dKrMm()),
                        String.format("%.2f", rec.result().dExitMm())
                };
                tableModel.addRow(row);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Ошибка загрузки истории: " + e.getMessage());
        }
    }

    private void generateRandomData() {
        Random rnd = new Random();
        qField.setText(String.valueOf(500 + rnd.nextInt(300)));
        p0Field.setText(String.valueOf(800_000 + rnd.nextInt(400_000)));
        p1Field.setText(String.valueOf(50_000 + rnd.nextInt(100_000)));
        t0Field.setText(String.valueOf(290 + rnd.nextInt(20)));
        muField.setText("0.95");
        nField.setText(String.valueOf(3 + rnd.nextInt(3)));
        angleField.setText(String.valueOf(10 + rnd.nextInt(10)));
        dInletField.setText("50");
    }

    private void clearFields() {
        qField.setText(""); p0Field.setText(""); p1Field.setText(""); t0Field.setText("");
        muField.setText(""); nField.setText(""); angleField.setText(""); dInletField.setText("");
        resultArea.setText("");
    }

    private class DiagramPanel extends JPanel {
        private LanceInput input;
        private LavalResult result;

        public void setData(LanceInput input, LavalResult result) {
            this.input = input; this.result = result; repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (result == null) {
                g2.drawString("Сделайте расчёт, чтобы увидеть схему сопла Лаваля.", getWidth() / 2 - 150, getHeight() / 2);
                return;
            }

            int w = getWidth(); int h = getHeight(); int centerY = h / 2; int startX = 100;
            double maxLength = Math.max(result.lConvMm() + result.lDivMm(), 1.0);
            double scaleX = (w - 200.0) / maxLength;
            double maxDiameter = Math.max(input.dInletMm(), result.dExitMm());
            double scaleY = (h - 200.0) / maxDiameter;
            int lConv = (int) (result.lConvMm() * scaleX); int lDiv = (int) (result.lDivMm() * scaleX);
            int rIn = (int) (input.dInletMm() / 2.0 * scaleY); int rKr = (int) (result.dKrMm() / 2.0 * scaleY);
            int rOut = (int) (result.dExitMm() / 2.0 * scaleY);

            Path2D.Double nozzle = new Path2D.Double();
            nozzle.moveTo(startX, centerY - rIn); nozzle.lineTo(startX + lConv, centerY - rKr);
            nozzle.lineTo(startX + lConv + lDiv, centerY - rOut); nozzle.lineTo(startX + lConv + lDiv, centerY + rOut);
            nozzle.lineTo(startX + lConv, centerY + rKr); nozzle.lineTo(startX, centerY + rIn); nozzle.closePath();

            g2.setColor(new Color(200, 220, 255)); g2.fill(nozzle);
            g2.setColor(Color.BLACK); g2.setStroke(new BasicStroke(2)); g2.draw(nozzle);
            g2.setColor(Color.RED); g2.drawLine(startX - 20, centerY, startX + lConv + lDiv + 50, centerY);

            g2.setColor(Color.BLACK); g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString("Вход: d=" + input.dInletMm() + " мм", startX - 80, centerY - rIn - 10);
            g2.setColor(Color.BLUE);
            g2.drawString("Критич. сечение: d=" + String.format("%.2f", result.dKrMm()) + " мм", startX + lConv - 50, centerY + rKr + 20);
            g2.drawLine(startX + lConv, centerY - rKr, startX + lConv, centerY + rKr);
            g2.setColor(Color.BLACK);
            g2.drawString("Выход: d=" + String.format("%.2f", result.dExitMm()) + " мм", startX + lConv + lDiv - 50, centerY - rOut - 10);
            g2.setColor(Color.GRAY);
            g2.drawString("L конф = " + String.format("%.1f", result.lConvMm()) + " мм", startX + lConv/2 - 30, centerY - rIn - 30);
            g2.drawString("L диф = " + String.format("%.1f", result.lDivMm()) + " мм", startX + lConv + lDiv/2 - 30, centerY - rOut - 30);
            g2.setColor(Color.BLACK); g2.setFont(new Font("Arial", Font.BOLD, 16));
            g2.drawString("Схема сопла Лаваля", w / 2 - 80, 30);
        }
    }
}