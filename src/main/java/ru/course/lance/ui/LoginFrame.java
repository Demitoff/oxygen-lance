package ru.course.lance.ui;

import ru.course.lance.dao.CalculationRepository;
import ru.course.lance.dao.UserRepository;
import ru.course.lance.model.User;

import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final UserRepository users;
    private final CalculationRepository calcs;
    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);

    public LoginFrame(UserRepository users, CalculationRepository calcs) {
        super("Вход в систему");
        this.users = users;
        this.calcs = calcs;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(350, 200);
        setLocationRelativeTo(null);

        JPanel form = new JPanel(new GridLayout(2, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        form.add(new JLabel("Логин:"));
        form.add(usernameField);
        form.add(new JLabel("Пароль:"));
        form.add(passwordField);

        JButton loginBtn = new JButton("Войти");
        JButton registerBtn = new JButton("Регистрация");
        JPanel buttons = new JPanel();
        buttons.add(loginBtn);
        buttons.add(registerBtn);

        loginBtn.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void doLogin() {
        try {
            String u = usernameField.getText().trim();
            String p = new String(passwordField.getPassword());

            if (users.authenticate(u, p)) {
                User user = users.findByUsername(u).orElseThrow();
                dispose();
                // Передаем данные вошедшего пользователя
                new MainFrame(users, calcs, user).setVisible(true);
            } else {
                JOptionPane.showMessageDialog(this, "Неверный логин или пароль", "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doRegister() {
        try {
            String u = usernameField.getText().trim();
            String p = new String(passwordField.getPassword());
            users.register(u, p);
            JOptionPane.showMessageDialog(this, "Пользователь создан");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }
}