package view;

import controller.AuthController;
import model.Student;
import model.User;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

/**
 * Entry window providing Login and Student Registration tabs.
 */
public class LoginFrame extends JFrame {

    private final AuthController authController = new AuthController();

    public LoginFrame() {
        setTitle("SkillLedger — Sign In");
        setSize(460, 340);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel header = new JLabel("SkillLedger Campus Time-Credit Platform", SwingConstants.CENTER);
        header.setFont(header.getFont().deriveFont(Font.BOLD, 15f));
        root.add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Login", buildLoginPanel());
        tabs.addTab("Register", buildRegisterPanel());
        root.add(tabs, BorderLayout.CENTER);

        add(root);
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField identifierField = new JTextField(18);
        JPasswordField passwordField = new JPasswordField(18);
        JButton loginButton = new JButton("Login");

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Email or Matric No:"), gbc);
        gbc.gridx = 1;
        panel.add(identifierField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        panel.add(loginButton, gbc);

        JLabel demoHint = new JLabel(
                "<html><center>Demo: B032610855 (Student) or ADMIN001 (Admin)<br>Password: password123</center></html>",
                SwingConstants.CENTER
        );
        demoHint.setForeground(Color.DARK_GRAY);
        demoHint.setFont(demoHint.getFont().deriveFont(11f));
        gbc.gridy = 3;
        panel.add(demoHint, gbc);

        loginButton.addActionListener(e -> {
            String identifier = identifierField.getText();
            String password = new String(passwordField.getPassword());
            try {
                User user = authController.login(identifier, password);
                dispose();
                new SkillLedgerFrame(user).setVisible(true);
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Database error: " + ex.getMessage());
            }
        });

        passwordField.addActionListener(e -> loginButton.doClick());
        return panel;
    }

    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField fullNameField = new JTextField(18);
        JTextField matricField = new JTextField(18);
        JTextField emailField = new JTextField(18);
        JPasswordField passwordField = new JPasswordField(18);
        JButton registerButton = new JButton("Create Student Account (+10.00 Credits)");

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Full Name:"), gbc);
        gbc.gridx = 1;
        panel.add(fullNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Matric No:"), gbc);
        gbc.gridx = 1;
        panel.add(matricField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        panel.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        panel.add(registerButton, gbc);

        registerButton.addActionListener(e -> {
            String fullName = fullNameField.getText();
            String matricNo = matricField.getText();
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());

            try {
                Student student = authController.registerStudent(fullName, matricNo, email, password);
                JOptionPane.showMessageDialog(
                        this,
                        "Account created! 10.00 starter Time-Credits granted.",
                        "Registration Successful",
                        JOptionPane.INFORMATION_MESSAGE
                );
                dispose();
                new SkillLedgerFrame(student).setVisible(true);
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Database error: " + ex.getMessage());
            }
        });

        return panel;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Authentication Error", JOptionPane.ERROR_MESSAGE);
    }
}
