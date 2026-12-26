package view;

import controller.SkillLedgerController;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class SkillLedgerFrame implements ActionListener {

    private final SkillLedgerController controller = new SkillLedgerController();

    private JFrame frame;
    private JPanel topPanel;
    private JPanel centerPanel;
    private JPanel formPanel;
    private JPanel bottomPanel;

    private JButton btnUsers;
    private JButton btnSkills;
    private JButton btnBookings;
    private JButton btnLedger;
    private JButton btnSaveSkill;

    private JLabel lblUserId;
    private JTextField txtUserId;
    private JTextArea txtOutput;

    private JLabel lblTutorId;
    private JTextField txtTutorId;
    private JLabel lblTitle;
    private JTextField txtTitle;
    private JLabel lblDesc;
    private JTextField txtDesc;
    private JLabel lblCategory;
    private JTextField txtCategory;
    private JLabel lblDifficulty;
    private JComboBox<Skill.Difficulty> cmbDifficulty;
    private JLabel lblRate;
    private JTextField txtRate;

    public void createAndShowGUI() {
        frame = new JFrame("SkillLedger - Pre Demo 1");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(850, 550);
        frame.setLayout(new BorderLayout(8, 8));

        // Top panel (FlowLayout is default for JPanel) with query buttons
        topPanel = new JPanel(new FlowLayout());
        btnUsers = new JButton("Active Users");
        btnSkills = new JButton("Active Skills");
        btnBookings = new JButton("Bookings");
        lblUserId = new JLabel("User ID:");
        txtUserId = new JTextField("1", 5);
        btnLedger = new JButton("View Ledger");

        btnUsers.addActionListener(this);
        btnSkills.addActionListener(this);
        btnBookings.addActionListener(this);
        btnLedger.addActionListener(this);

        topPanel.add(btnUsers);
        topPanel.add(btnSkills);
        topPanel.add(btnBookings);
        topPanel.add(lblUserId);
        topPanel.add(txtUserId);
        topPanel.add(btnLedger);

        // Center panel with JTextArea inside JScrollPane
        centerPanel = new JPanel(new BorderLayout());
        txtOutput = new JTextArea(14, 70);
        txtOutput.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(txtOutput);
        centerPanel.add(scrollPane, BorderLayout.CENTER);

        // Bottom / Form panel (GridLayout) to add a new skill
        bottomPanel = new JPanel(new BorderLayout(5, 5));
        formPanel = new JPanel(new GridLayout(3, 4, 6, 6));

        lblTutorId = new JLabel("Tutor ID:");
        txtTutorId = new JTextField("1");
        lblTitle = new JLabel("Skill Title:");
        txtTitle = new JTextField();
        lblDesc = new JLabel("Description:");
        txtDesc = new JTextField();
        lblCategory = new JLabel("Category:");
        txtCategory = new JTextField("Programming & Software");
        lblDifficulty = new JLabel("Difficulty:");
        cmbDifficulty = new JComboBox<>(Skill.Difficulty.values());
        lblRate = new JLabel("Rate/Hr:");
        txtRate = new JTextField("2.00");

        formPanel.add(lblTutorId);
        formPanel.add(txtTutorId);
        formPanel.add(lblTitle);
        formPanel.add(txtTitle);
        formPanel.add(lblDesc);
        formPanel.add(txtDesc);
        formPanel.add(lblCategory);
        formPanel.add(txtCategory);
        formPanel.add(lblDifficulty);
        formPanel.add(cmbDifficulty);
        formPanel.add(lblRate);
        formPanel.add(txtRate);

        btnSaveSkill = new JButton("Add New Skill");
        btnSaveSkill.addActionListener(this);

        bottomPanel.add(formPanel, BorderLayout.CENTER);
        bottomPanel.add(btnSaveSkill, BorderLayout.SOUTH);

        frame.add(topPanel, BorderLayout.NORTH);
        frame.add(centerPanel, BorderLayout.CENTER);
        frame.add(bottomPanel, BorderLayout.SOUTH);

        loadUsers();
        frame.setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object source = e.getSource();

        if (source == btnUsers) {
            loadUsers();
        } else if (source == btnSkills) {
            loadSkills();
        } else if (source == btnBookings) {
            loadBookings();
        } else if (source == btnLedger) {
            loadLedger();
        } else if (source == btnSaveSkill) {
            saveSkill();
        }
    }

    private void loadUsers() {
        try {
            List<User> users = controller.getActiveUsers();
            StringBuilder sb = new StringBuilder("--- Active Users (" + users.size() + ") ---\n");
            for (User u : users) {
                sb.append(String.format("[%d] %s (%s) | Role: %s | Available: %s | Escrow: %s | Tier: %s%n",
                        u.getUserId(), u.getFullName(), u.getMatricNo(), u.getRole(),
                        u.getAvailableCredits(), u.getEscrowCredits(), u.getTutorTier()));
            }
            txtOutput.setText(sb.toString());
        } catch (SQLException ex) {
            showError("Failed to load users: " + ex.getMessage());
        }
    }

    private void loadSkills() {
        try {
            List<Skill> skills = controller.getActiveSkills();
            StringBuilder sb = new StringBuilder("--- Active Skills (" + skills.size() + ") ---\n");
            for (Skill s : skills) {
                sb.append(String.format("[%d] %s | Category: %s | Level: %s | Rate: %s credits/hr (Tutor ID: %d)%n",
                        s.getSkillId(), s.getTitle(), s.getCategory(),
                        s.getDifficulty(), s.getBaseCreditRate(), s.getTutorId()));
            }
            txtOutput.setText(sb.toString());
        } catch (SQLException ex) {
            showError("Failed to load skills: " + ex.getMessage());
        }
    }

    private void loadBookings() {
        try {
            List<Booking> bookings = controller.getAllBookings();
            StringBuilder sb = new StringBuilder("--- Bookings (" + bookings.size() + ") ---\n");
            for (Booking b : bookings) {
                sb.append(String.format("[%d] Skill #%d | Learner #%d -> Tutor #%d | %s | %s hrs (%s credits) | Status: %s | QR Verified: %s%n",
                        b.getBookingId(), b.getSkillId(), b.getLearnerId(), b.getTutorId(),
                        b.getSessionDatetime(), b.getDurationHours(), b.getCalculatedCredits(),
                        b.getStatus(), b.isQrVerified()));
            }
            txtOutput.setText(sb.toString());
        } catch (SQLException ex) {
            showError("Failed to load bookings: " + ex.getMessage());
        }
    }

    private void loadLedger() {
        try {
            int userId = Integer.parseInt(txtUserId.getText().trim());
            List<CreditTransaction> txs = controller.getTransactionsByUser(userId);
            StringBuilder sb = new StringBuilder("--- Credit Ledger for User #" + userId + " (" + txs.size() + " entries) ---\n");
            for (CreditTransaction tx : txs) {
                sb.append(String.format("[%d] Type: %-13s | Amount: %6s | Booking ID: %-4s | %s%n",
                        tx.getTransactionId(), tx.getTransactionType(), tx.getAmount(),
                        (tx.getBookingId() == null ? "N/A" : tx.getBookingId()), tx.getRemarks()));
            }
            txtOutput.setText(sb.toString());
        } catch (NumberFormatException ex) {
            showError("Please enter a valid numeric User ID.");
        } catch (SQLException ex) {
            showError("Failed to load ledger: " + ex.getMessage());
        }
    }

    private void saveSkill() {
        try {
            int tutorId = Integer.parseInt(txtTutorId.getText().trim());
            String title = txtTitle.getText().trim();
            String desc = txtDesc.getText().trim();
            String category = txtCategory.getText().trim();
            Skill.Difficulty difficulty = (Skill.Difficulty) cmbDifficulty.getSelectedItem();
            BigDecimal rate = new BigDecimal(txtRate.getText().trim());

            if (title.isEmpty() || category.isEmpty()) {
                showError("Title and category are required.");
                return;
            }

            Skill newSkill = new Skill(tutorId, title, desc, category, difficulty, rate);
            if (controller.addSkill(newSkill)) {
                JOptionPane.showMessageDialog(frame, "Skill added to skillledger_db!");
                txtTitle.setText("");
                txtDesc.setText("");
                loadSkills();
            }
        } catch (NumberFormatException ex) {
            showError("Please enter valid numeric values for Tutor ID and Rate/Hr.");
        } catch (SQLException ex) {
            showError("Database error: " + ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}