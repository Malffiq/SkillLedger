package view;

import controller.SkillLedgerController;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Role-based main application window for Students and Administrators.
 */
public class SkillLedgerFrame extends JFrame {

    private final User currentUser;
    private final SkillLedgerController controller = new SkillLedgerController();
    private final DefaultTableModel tableModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable dataTable = new JTable(tableModel);
    private final JTextField userIdField;

    public SkillLedgerFrame(User currentUser) {
        this.currentUser = currentUser;
        this.userIdField = new JTextField(String.valueOf(currentUser.getUserId()), 6);

        setTitle(currentUser.getDashboardTitle());
        setSize(940, 560);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        dataTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        dataTable.setRowHeight(24);
        dataTable.getTableHeader().setReorderingAllowed(false);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.add(buildHeaderBar(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", buildRecordsPanel());
        tabs.addTab("Add Skill", buildAddSkillPanel());
        root.add(tabs, BorderLayout.CENTER);

        add(root);
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout(8, 8));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        String infoText = String.format(
                "%s (%s)  |  Role: %s  |  Tier: %s  |  Available: %s  |  Escrow: %s",
                currentUser.getFullName(),
                currentUser.getMatricNo(),
                currentUser.getRole(),
                currentUser.getTutorTier(),
                currentUser.getAvailableCredits(),
                currentUser.getEscrowCredits()
        );
        JLabel userInfoLabel = new JLabel(infoText);
        userInfoLabel.setFont(userInfoLabel.getFont().deriveFont(Font.BOLD, 12.5f));

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        header.add(userInfoLabel, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);
        return header;
    }

    private JPanel buildRecordsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        if (currentUser.canManageAllUsers()) {
            JButton btnUsers = new JButton("Active Users");
            JButton btnSkills = new JButton("Active Skills");
            JButton btnBookings = new JButton("All Bookings");
            JButton btnLedger = new JButton("Ledger by User ID:");

            topBar.add(btnUsers);
            topBar.add(btnSkills);
            topBar.add(btnBookings);
            topBar.add(btnLedger);
            topBar.add(userIdField);

            btnUsers.addActionListener(e -> loadUsers());
            btnSkills.addActionListener(e -> loadSkills());
            btnBookings.addActionListener(e -> loadAllBookings());
            btnLedger.addActionListener(e -> loadLedgerByInput());

            loadUsers();
        } else {
            JButton btnSkills = new JButton("Active Skills");
            JButton btnMyBookings = new JButton("My Bookings");
            JButton btnMyLedger = new JButton("My Ledger");

            topBar.add(btnSkills);
            topBar.add(btnMyBookings);
            topBar.add(btnMyLedger);

            btnSkills.addActionListener(e -> loadSkills());
            btnMyBookings.addActionListener(e -> loadMyBookings());
            btnMyLedger.addActionListener(e -> loadLedgerForUser(currentUser.getUserId()));

            loadSkills();
        }

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(dataTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAddSkillPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField tutorIdField = new JTextField(String.valueOf(currentUser.getUserId()), 20);
        JTextField titleField = new JTextField(20);
        JTextField descField = new JTextField(20);
        JTextField categoryField = new JTextField("Programming & Software", 20);
        JComboBox<Skill.Difficulty> difficultyBox = new JComboBox<>(Skill.Difficulty.values());
        JTextField rateField = new JTextField("2.00", 20);
        JButton saveButton = new JButton("Save Skill to Database");

        int row = 0;
        if (currentUser.canManageAllUsers()) {
            gbc.gridx = 0;
            gbc.gridy = row;
            panel.add(new JLabel("Tutor User ID:"), gbc);
            gbc.gridx = 1;
            panel.add(tutorIdField, gbc);
            row++;
        }

        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel("Skill Title:"), gbc);
        gbc.gridx = 1;
        panel.add(titleField, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1;
        panel.add(descField, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel("Category:"), gbc);
        gbc.gridx = 1;
        panel.add(categoryField, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel("Difficulty:"), gbc);
        gbc.gridx = 1;
        panel.add(difficultyBox, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel("Base Credit Rate:"), gbc);
        gbc.gridx = 1;
        panel.add(rateField, gbc);
        row++;

        gbc.gridx = 1;
        gbc.gridy = row;
        panel.add(saveButton, gbc);

        saveButton.addActionListener(e -> {
            try {
                int tutorId = currentUser.canManageAllUsers()
                        ? Integer.parseInt(tutorIdField.getText().trim())
                        : currentUser.getUserId();
                String title = titleField.getText().trim();
                String desc = descField.getText().trim();
                String category = categoryField.getText().trim();
                Skill.Difficulty difficulty = (Skill.Difficulty) difficultyBox.getSelectedItem();
                BigDecimal rate = new BigDecimal(rateField.getText().trim());

                Skill newSkill = new Skill(tutorId, title, desc, category, difficulty, rate);
                if (controller.addSkill(newSkill)) {
                    JOptionPane.showMessageDialog(this, "Skill added to skillledger_db!");
                    titleField.setText("");
                    descField.setText("");
                }
            } catch (NumberFormatException ex) {
                showError("Please enter valid numeric values for Tutor ID and Credit Rate.");
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Database error: " + ex.getMessage());
            }
        });

        return panel;
    }

    private void loadUsers() {
        try {
            List<User> users = controller.getActiveUsers();
            tableModel.setDataVector(new Object[0][0], new Object[]{
                    "ID", "Full Name", "Matric No", "Role", "Available", "Escrow", "Tier"
            });
            for (User u : users) {
                tableModel.addRow(new Object[]{
                        u.getUserId(), u.getFullName(), u.getMatricNo(), u.getRole(),
                        u.getAvailableCredits(), u.getEscrowCredits(), u.getTutorTier()
                });
            }
        } catch (SQLException ex) {
            showError("Failed to load users: " + ex.getMessage());
        }
    }

    private void loadSkills() {
        try {
            List<Skill> skills = controller.getActiveSkills();
            tableModel.setDataVector(new Object[0][0], new Object[]{
                    "ID", "Tutor ID", "Title", "Category", "Difficulty", "Rate/Hr"
            });
            for (Skill s : skills) {
                tableModel.addRow(new Object[]{
                        s.getSkillId(), s.getTutorId(), s.getTitle(),
                        s.getCategory(), s.getDifficulty(), s.getBaseCreditRate()
                });
            }
        } catch (SQLException ex) {
            showError("Failed to load skills: " + ex.getMessage());
        }
    }

    private void loadAllBookings() {
        try {
            populateBookingsTable(controller.getAllBookings());
        } catch (SQLException ex) {
            showError("Failed to load bookings: " + ex.getMessage());
        }
    }

    private void loadMyBookings() {
        try {
            populateBookingsTable(controller.getBookingsByUser(currentUser.getUserId()));
        } catch (SQLException ex) {
            showError("Failed to load your bookings: " + ex.getMessage());
        }
    }

    private void populateBookingsTable(List<Booking> bookings) {
        tableModel.setDataVector(new Object[0][0], new Object[]{
                "ID", "Skill ID", "Learner ID", "Tutor ID", "Session", "Hours", "Credits", "Status", "QR Verified"
        });
        for (Booking b : bookings) {
            tableModel.addRow(new Object[]{
                    b.getBookingId(), b.getSkillId(), b.getLearnerId(), b.getTutorId(),
                    b.getSessionDatetime(), b.getDurationHours(), b.getCalculatedCredits(),
                    b.getStatus(), b.isQrVerified()
            });
        }
    }

    private void loadLedgerByInput() {
        try {
            int userId = Integer.parseInt(userIdField.getText().trim());
            loadLedgerForUser(userId);
        } catch (NumberFormatException ex) {
            showError("Please enter a valid numeric User ID.");
        }
    }

    private void loadLedgerForUser(int userId) {
        try {
            List<CreditTransaction> txs = controller.getTransactionsByUser(userId);
            tableModel.setDataVector(new Object[0][0], new Object[]{
                    "TX ID", "User ID", "Booking ID", "Type", "Amount", "Remarks"
            });
            for (CreditTransaction tx : txs) {
                tableModel.addRow(new Object[]{
                        tx.getTransactionId(), tx.getUserId(),
                        (tx.getBookingId() == null ? "N/A" : tx.getBookingId()),
                        tx.getTransactionType(), tx.getAmount(), tx.getRemarks()
                });
            }
        } catch (SQLException ex) {
            showError("Failed to load ledger: " + ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
