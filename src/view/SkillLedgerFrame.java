package view;

import com.google.zxing.NotFoundException;
import com.google.zxing.WriterException;
import controller.SkillLedgerController;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.SwapMatch;
import model.User;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import util.ChartHelper;
import util.PDFExporter;
import util.QRCodeUtil;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Role-based tabbed main window for SkillLedger supporting Search/Filter, Skill CRUD,
 * Weighted Credit Booking, Atomic Escrow Lifecycle, ZXing QR Passes, Smart Reciprocal
 * Matchmaking, OpenPDF Transcript Export, and JFreeChart Analytics.
 */
public class SkillLedgerFrame extends JFrame {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String ALL_CATEGORIES = "All Categories";
    private static final String ALL_OPTION = "All";

    private User currentUser;
    private final SkillLedgerController controller = new SkillLedgerController();
    private final JLabel userInfoLabel = new JLabel();

    // Skill Marketplace state
    private final DefaultTableModel skillTableModel = createReadOnlyTableModel(
            "ID", "Title", "Category", "Difficulty", "Rate/Hr", "Tutor", "Tier", "Status"
    );
    private final JTable skillTable = new JTable(skillTableModel);
    private final JTextField skillKeywordField = new JTextField(14);
    private final JComboBox<String> skillCategoryBox = new JComboBox<>();
    private final JComboBox<String> skillDifficultyBox = new JComboBox<>(
            new String[]{ALL_OPTION, "BEGINNER", "INTERMEDIATE", "ADVANCED"}
    );
    private final JComboBox<String> skillTierBox = new JComboBox<>(
            new String[]{ALL_OPTION, "BRONZE", "SILVER", "GOLD"}
    );
    private final JCheckBox skillShowDeletedBox = new JCheckBox("Show Deleted");
    private List<Skill> displayedSkills = new ArrayList<>();

    // Smart Matches state
    private final DefaultTableModel matchTableModel = createReadOnlyTableModel(
            "Match %", "Type", "Recommended Skill", "Tutor", "Tier", "Rate/Hr", "Your Swap Skill", "Reason"
    );
    private final JTable matchTable = new JTable(matchTableModel);
    private List<SwapMatch> displayedMatches = new ArrayList<>();

    // Bookings state
    private final DefaultTableModel bookingTableModel = createReadOnlyTableModel(
            "ID", "Skill", "Learner", "Tutor", "Session", "Hours", "Credits", "Status", "QR Verified"
    );
    private final JTable bookingTable = new JTable(bookingTableModel);
    private final JTextField bookingKeywordField = new JTextField(16);
    private final JComboBox<String> bookingStatusBox = new JComboBox<>(
            new String[]{ALL_OPTION, "PENDING", "CONFIRMED", "COMPLETED", "CANCELLED"}
    );
    private List<Booking> displayedBookings = new ArrayList<>();

    // Ledger state
    private final DefaultTableModel ledgerTableModel = createReadOnlyTableModel(
            "TX ID", "User ID", "Booking ID", "Type", "Amount", "Remarks", "Created At"
    );
    private final JTable ledgerTable = new JTable(ledgerTableModel);
    private final JTextField ledgerUserIdField;

    // Analytics state
    private final JLabel kpiActiveSkillsValue = new JLabel("0", SwingConstants.CENTER);
    private final JLabel kpiCompletedSessionsValue = new JLabel("0", SwingConstants.CENTER);
    private final JLabel kpiCreditsEarnedValue = new JLabel("0.00", SwingConstants.CENTER);
    private final JLabel kpiCreditsSpentValue = new JLabel("0.00", SwingConstants.CENTER);
    private final JPanel chartsContainer = new JPanel(new GridLayout(1, 2, 12, 12));

    // Admin User Management state
    private final DefaultTableModel userTableModel = createReadOnlyTableModel(
            "ID", "Full Name", "Matric No", "Email", "Role", "Available", "Escrow", "Tier", "Status"
    );
    private final JTable userTable = new JTable(userTableModel);
    private final JTextField userKeywordField = new JTextField(16);
    private final JCheckBox userShowDeletedBox = new JCheckBox("Show Deleted");
    private List<User> displayedUsers = new ArrayList<>();

    public SkillLedgerFrame(User currentUser) {
        this.currentUser = currentUser;
        this.ledgerUserIdField = new JTextField(String.valueOf(currentUser.getUserId()), 6);

        setTitle(currentUser.getDashboardTitle());
        setSize(1160, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        configureTable(skillTable);
        configureTable(matchTable);
        configureTable(bookingTable);
        configureTable(ledgerTable);
        configureTable(userTable);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.add(buildHeaderBar(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Skill Marketplace", buildSkillMarketplacePanel());
        tabs.addTab("Smart Matches", buildSmartMatchesPanel());
        tabs.addTab(currentUser.canManageAllUsers() ? "All Bookings" : "My Bookings", buildBookingsPanel());
        tabs.addTab(currentUser.canManageAllUsers() ? "Credit Ledger" : "My Ledger", buildLedgerPanel());
        tabs.addTab("Analytics & Reports", buildAnalyticsPanel());
        if (currentUser.canManageAllUsers()) {
            tabs.addTab("User Management", buildUserManagementPanel());
        }
        root.add(tabs, BorderLayout.CENTER);

        add(root);

        updateHeaderText();
        refreshCategoryOptions(false);
        loadSkills();
        loadMatches();
        loadBookings();
        loadLedgerForUser(currentUser.getUserId());
        refreshAnalytics();
        if (currentUser.canManageAllUsers()) {
            loadUsers();
        }
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout(8, 8));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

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

    private void updateHeaderText() {
        userInfoLabel.setText(String.format(
                "%s (%s)  |  Role: %s  |  Tier: %s  |  Rep: %s  |  Available: %s  |  Escrow: %s",
                currentUser.getFullName(),
                currentUser.getMatricNo(),
                currentUser.getRole(),
                currentUser.getTutorTier(),
                currentUser.getReputationScore(),
                currentUser.getAvailableCredits(),
                currentUser.getEscrowCredits()
        ));
    }

    private void refreshCurrentUserHeader() {
        try {
            User refreshed = controller.refreshUser(currentUser.getUserId());
            if (refreshed != null) {
                currentUser = refreshed;
                updateHeaderText();
            }
        } catch (SQLException ex) {
            showError("Failed to refresh account balance: " + ex.getMessage());
        }
    }

    private JPanel buildSkillMarketplacePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterBar.add(new JLabel("Search:"));
        filterBar.add(skillKeywordField);
        filterBar.add(new JLabel("Category:"));
        filterBar.add(skillCategoryBox);
        filterBar.add(new JLabel("Difficulty:"));
        filterBar.add(skillDifficultyBox);
        filterBar.add(new JLabel("Tier:"));
        filterBar.add(skillTierBox);
        if (currentUser.canManageAllUsers()) {
            filterBar.add(skillShowDeletedBox);
        }

        JButton searchBtn = new JButton("Search");
        JButton resetBtn = new JButton("Reset");
        filterBar.add(searchBtn);
        filterBar.add(resetBtn);

        searchBtn.addActionListener(e -> loadSkills());
        skillKeywordField.addActionListener(e -> loadSkills());
        skillShowDeletedBox.addActionListener(e -> loadSkills());
        resetBtn.addActionListener(e -> {
            skillKeywordField.setText("");
            skillCategoryBox.setSelectedIndex(0);
            skillDifficultyBox.setSelectedIndex(0);
            skillTierBox.setSelectedIndex(0);
            skillShowDeletedBox.setSelected(false);
            loadSkills();
        });

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton addBtn = new JButton("+ Add Skill");
        JButton bookBtn = new JButton("Book Session");
        JButton viewBtn = new JButton("View Details");
        JButton editBtn = new JButton("Edit Selected");
        JButton deleteBtn = new JButton("Soft Delete");

        actionBar.add(addBtn);
        actionBar.add(bookBtn);
        actionBar.add(viewBtn);
        actionBar.add(editBtn);
        actionBar.add(deleteBtn);

        addBtn.addActionListener(e -> openSkillDialog(null));
        bookBtn.addActionListener(e -> bookSelectedSkill());
        viewBtn.addActionListener(e -> viewSelectedSkill());
        editBtn.addActionListener(e -> editSelectedSkill());
        deleteBtn.addActionListener(e -> softDeleteSelectedSkill());

        if (currentUser.canManageAllUsers()) {
            JButton restoreBtn = new JButton("Restore");
            restoreBtn.addActionListener(e -> restoreSelectedSkill());
            actionBar.add(restoreBtn);
        }

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(skillTable), BorderLayout.CENTER);
        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildSmartMatchesPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel info = new JLabel(
                "Smart Reciprocal Matchmaking highlights two-way mutual swaps, complementary skills, and affordable peer tutors."
        );
        info.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 4));

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton refreshBtn = new JButton("Refresh Matches");
        JButton bookMatchBtn = new JButton("Book Recommended Skill");
        actionBar.add(refreshBtn);
        actionBar.add(bookMatchBtn);

        refreshBtn.addActionListener(e -> loadMatches());
        bookMatchBtn.addActionListener(e -> bookSelectedMatch());

        panel.add(info, BorderLayout.NORTH);
        panel.add(new JScrollPane(matchTable), BorderLayout.CENTER);
        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildBookingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterBar.add(new JLabel("Search:"));
        filterBar.add(bookingKeywordField);
        filterBar.add(new JLabel("Status:"));
        filterBar.add(bookingStatusBox);

        JButton searchBtn = new JButton("Search");
        JButton resetBtn = new JButton("Reset");
        filterBar.add(searchBtn);
        filterBar.add(resetBtn);

        searchBtn.addActionListener(e -> loadBookings());
        bookingKeywordField.addActionListener(e -> loadBookings());
        resetBtn.addActionListener(e -> {
            bookingKeywordField.setText("");
            bookingStatusBox.setSelectedIndex(0);
            loadBookings();
        });

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton confirmBtn = new JButton("Confirm Booking");
        JButton showQrBtn = new JButton("Show QR Pass");
        JButton completeBtn = new JButton("Verify QR & Complete");
        JButton cancelBtn = new JButton("Cancel & Refund");

        actionBar.add(confirmBtn);
        actionBar.add(showQrBtn);
        actionBar.add(completeBtn);
        actionBar.add(cancelBtn);

        confirmBtn.addActionListener(e -> confirmSelectedBooking());
        showQrBtn.addActionListener(e -> showSelectedBookingQrToken());
        completeBtn.addActionListener(e -> completeSelectedBooking());
        cancelBtn.addActionListener(e -> cancelSelectedBooking());

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(bookingTable), BorderLayout.CENTER);
        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildLedgerPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        if (currentUser.canManageAllUsers()) {
            topBar.add(new JLabel("User ID:"));
            topBar.add(ledgerUserIdField);
            JButton loadBtn = new JButton("Load Ledger");
            loadBtn.addActionListener(e -> loadLedgerByInput());
            ledgerUserIdField.addActionListener(e -> loadLedgerByInput());
            topBar.add(loadBtn);
        } else {
            JButton refreshBtn = new JButton("Refresh");
            refreshBtn.addActionListener(e -> loadLedgerForUser(currentUser.getUserId()));
            topBar.add(refreshBtn);
        }

        JButton exportPdfBtn = new JButton("Export PDF Transcript");
        exportPdfBtn.addActionListener(e -> exportPdfFromLedger());
        topBar.add(exportPdfBtn);

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(ledgerTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAnalyticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel kpiStrip = new JPanel(new GridLayout(1, 4, 10, 10));
        kpiStrip.add(buildKpiCard("Active Skills", kpiActiveSkillsValue));
        kpiStrip.add(buildKpiCard("Completed Sessions", kpiCompletedSessionsValue));
        kpiStrip.add(buildKpiCard("Credits Earned", kpiCreditsEarnedValue));
        kpiStrip.add(buildKpiCard("Credits Spent", kpiCreditsSpentValue));

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton refreshBtn = new JButton("Refresh Analytics");
        JButton exportBtn = new JButton("Export PDF Transcript");
        actionBar.add(refreshBtn);
        actionBar.add(exportBtn);

        refreshBtn.addActionListener(e -> refreshAnalytics());
        exportBtn.addActionListener(e -> exportTranscriptForUser(currentUser.getUserId()));

        panel.add(kpiStrip, BorderLayout.NORTH);
        panel.add(chartsContainer, BorderLayout.CENTER);
        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildKpiCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 20f));
        valueLabel.setForeground(new Color(30, 58, 138));
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildUserManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filterBar.add(new JLabel("Search:"));
        filterBar.add(userKeywordField);
        filterBar.add(userShowDeletedBox);

        JButton searchBtn = new JButton("Search");
        JButton resetBtn = new JButton("Reset");
        filterBar.add(searchBtn);
        filterBar.add(resetBtn);

        searchBtn.addActionListener(e -> loadUsers());
        userKeywordField.addActionListener(e -> loadUsers());
        userShowDeletedBox.addActionListener(e -> loadUsers());
        resetBtn.addActionListener(e -> {
            userKeywordField.setText("");
            userShowDeletedBox.setSelected(false);
            loadUsers();
        });

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton deleteBtn = new JButton("Soft Delete User");
        JButton restoreBtn = new JButton("Restore User");
        actionBar.add(deleteBtn);
        actionBar.add(restoreBtn);

        deleteBtn.addActionListener(e -> softDeleteSelectedUser());
        restoreBtn.addActionListener(e -> restoreSelectedUser());

        panel.add(filterBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);
        panel.add(actionBar, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshCategoryOptions(boolean preserveSelection) {
        String previous = preserveSelection && skillCategoryBox.getSelectedItem() != null
                ? skillCategoryBox.getSelectedItem().toString()
                : ALL_CATEGORIES;

        skillCategoryBox.removeAllItems();
        skillCategoryBox.addItem(ALL_CATEGORIES);
        try {
            for (String category : controller.getSkillCategories()) {
                skillCategoryBox.addItem(category);
            }
        } catch (SQLException ex) {
            showError("Failed to load categories: " + ex.getMessage());
        }
        skillCategoryBox.setSelectedItem(previous);
        if (skillCategoryBox.getSelectedIndex() < 0) {
            skillCategoryBox.setSelectedIndex(0);
        }
    }

    private void loadSkills() {
        String keyword = skillKeywordField.getText();
        String category = skillCategoryBox.getSelectedItem() == null
                ? null
                : skillCategoryBox.getSelectedItem().toString();
        String diffText = String.valueOf(skillDifficultyBox.getSelectedItem());
        Skill.Difficulty difficulty = ALL_OPTION.equals(diffText) ? null : Skill.Difficulty.valueOf(diffText);

        String tierText = String.valueOf(skillTierBox.getSelectedItem());
        User.TutorTier tier = ALL_OPTION.equals(tierText) ? null : User.TutorTier.valueOf(tierText);

        boolean includeDeleted = currentUser.canManageAllUsers() && skillShowDeletedBox.isSelected();

        try {
            displayedSkills = controller.searchSkills(keyword, category, difficulty, tier, includeDeleted, currentUser);
            skillTableModel.setRowCount(0);
            for (Skill s : displayedSkills) {
                skillTableModel.addRow(new Object[]{
                        s.getSkillId(),
                        s.getTitle(),
                        s.getCategory(),
                        s.getDifficulty(),
                        s.getBaseCreditRate(),
                        s.getTutorName() != null ? s.getTutorName() : ("ID " + s.getTutorId()),
                        s.getTutorTier(),
                        s.isDeleted() ? "Deleted" : "Active"
                });
            }
        } catch (SQLException ex) {
            showError("Failed to load skills: " + ex.getMessage());
        }
    }

    private void loadMatches() {
        try {
            displayedMatches = controller.getRecommendedMatches(currentUser);
            matchTableModel.setRowCount(0);
            for (SwapMatch match : displayedMatches) {
                Skill target = match.getTargetSkill();
                Skill offered = match.getUserOfferedSkill();
                matchTableModel.addRow(new Object[]{
                        match.getMatchScore() + "%",
                        match.getMatchType(),
                        target.getTitle(),
                        target.getTutorName() != null ? target.getTutorName() : ("ID " + target.getTutorId()),
                        target.getTutorTier(),
                        target.getBaseCreditRate(),
                        offered != null ? offered.getTitle() : "—",
                        match.getReason()
                });
            }
        } catch (SQLException ex) {
            showError("Failed to compute smart matches: " + ex.getMessage());
        }
    }

    private void bookSelectedMatch() {
        int row = matchTable.getSelectedRow();
        if (row < 0 || row >= displayedMatches.size()) {
            JOptionPane.showMessageDialog(this, "Please select a recommended match first.", "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Skill skill = displayedMatches.get(row).getTargetSkill();
        openBookDialog(skill);
    }

    private Skill getSelectedSkill() {
        int row = skillTable.getSelectedRow();
        if (row < 0 || row >= displayedSkills.size()) {
            JOptionPane.showMessageDialog(this, "Please select a skill listing first.", "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return displayedSkills.get(row);
    }

    private void openSkillDialog(Skill existingSkill) {
        List<String> categories = new ArrayList<>();
        try {
            categories = controller.getSkillCategories();
        } catch (SQLException ignored) {
            // Dialog includes default categories if DB lookup fails.
        }
        EditSkillDialog dialog = new EditSkillDialog(this, controller, currentUser, existingSkill, categories);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshCategoryOptions(true);
            loadSkills();
            loadMatches();
            refreshAnalytics();
        }
    }

    private void bookSelectedSkill() {
        Skill skill = getSelectedSkill();
        if (skill == null) {
            return;
        }
        openBookDialog(skill);
    }

    private void openBookDialog(Skill skill) {
        if (skill.isDeleted()) {
            showError("Deleted listings cannot be booked.");
            return;
        }
        if (skill.getTutorId() == currentUser.getUserId()) {
            showError("You cannot book your own skill listing.");
            return;
        }

        refreshCurrentUserHeader();
        BookSkillDialog dialog = new BookSkillDialog(this, controller, currentUser, skill);
        dialog.setVisible(true);
        if (dialog.isBooked()) {
            refreshAfterFinancialChange(false);
        }
    }

    private void viewSelectedSkill() {
        Skill skill = getSelectedSkill();
        if (skill == null) {
            return;
        }
        String details = String.format(
                "Skill ID: %d\nTitle: %s\nCategory: %s\nDifficulty: %s\nBase Rate: %s credits/hr\n" +
                        "Tutor: %s (%s)\nStatus: %s\nCreated: %s\n\nDescription:\n%s",
                skill.getSkillId(),
                skill.getTitle(),
                skill.getCategory(),
                skill.getDifficulty(),
                skill.getBaseCreditRate(),
                skill.getTutorName() != null ? skill.getTutorName() : ("ID " + skill.getTutorId()),
                skill.getTutorTier(),
                skill.isDeleted() ? "Deleted" : "Active",
                formatDateTime(skill.getCreatedAt()),
                (skill.getDescription() == null || skill.getDescription().isEmpty())
                        ? "(No description provided)"
                        : skill.getDescription()
        );
        JTextArea textArea = new JTextArea(details, 12, 42);
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(this, new JScrollPane(textArea), "Skill Details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void editSelectedSkill() {
        Skill skill = getSelectedSkill();
        if (skill == null) {
            return;
        }
        if (skill.isDeleted()) {
            showError("Deleted listings cannot be edited. Restore the listing first.");
            return;
        }
        if (!currentUser.canManageAllUsers() && skill.getTutorId() != currentUser.getUserId()) {
            showError("You can only edit your own skill listings.");
            return;
        }
        openSkillDialog(skill);
    }

    private void softDeleteSelectedSkill() {
        Skill skill = getSelectedSkill();
        if (skill == null) {
            return;
        }
        if (skill.isDeleted()) {
            JOptionPane.showMessageDialog(this, "This skill listing is already deleted.", "Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (!currentUser.canManageAllUsers() && skill.getTutorId() != currentUser.getUserId()) {
            showError("You can only delete your own skill listings.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Soft-delete skill \"" + skill.getTitle() + "\"?\nIt will be hidden from the active marketplace.",
                "Confirm Soft Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (controller.softDeleteSkill(skill.getSkillId(), currentUser)) {
                JOptionPane.showMessageDialog(this, "Skill soft-deleted successfully.");
                refreshCategoryOptions(true);
                loadSkills();
                loadMatches();
                refreshAnalytics();
            }
        } catch (IllegalArgumentException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to soft-delete skill: " + ex.getMessage());
        }
    }

    private void restoreSelectedSkill() {
        Skill skill = getSelectedSkill();
        if (skill == null) {
            return;
        }
        if (!skill.isDeleted()) {
            JOptionPane.showMessageDialog(this, "This skill listing is already active.", "Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            if (controller.restoreSkill(skill.getSkillId(), currentUser)) {
                JOptionPane.showMessageDialog(this, "Skill listing restored successfully.");
                refreshCategoryOptions(true);
                loadSkills();
                loadMatches();
                refreshAnalytics();
            }
        } catch (SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to restore skill: " + ex.getMessage());
        }
    }

    private void loadBookings() {
        String keyword = bookingKeywordField.getText();
        String statusText = String.valueOf(bookingStatusBox.getSelectedItem());
        Booking.Status status = ALL_OPTION.equals(statusText) ? null : Booking.Status.valueOf(statusText);

        try {
            displayedBookings = controller.searchBookings(currentUser, keyword, status);
            bookingTableModel.setRowCount(0);
            for (Booking b : displayedBookings) {
                bookingTableModel.addRow(new Object[]{
                        b.getBookingId(),
                        b.getSkillTitle() != null ? b.getSkillTitle() : ("Skill " + b.getSkillId()),
                        b.getLearnerName() != null ? b.getLearnerName() : ("ID " + b.getLearnerId()),
                        b.getTutorName() != null ? b.getTutorName() : ("ID " + b.getTutorId()),
                        formatDateTime(b.getSessionDatetime()),
                        b.getDurationHours(),
                        b.getCalculatedCredits(),
                        b.getStatus(),
                        b.isQrVerified() ? "Yes" : "No"
                });
            }
        } catch (SQLException ex) {
            showError("Failed to load bookings: " + ex.getMessage());
        }
    }

    private Booking getSelectedBooking() {
        int row = bookingTable.getSelectedRow();
        if (row < 0 || row >= displayedBookings.size()) {
            JOptionPane.showMessageDialog(this, "Please select a booking first.", "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return displayedBookings.get(row);
    }

    private void confirmSelectedBooking() {
        Booking booking = getSelectedBooking();
        if (booking == null) {
            return;
        }
        try {
            String qrToken = controller.confirmBooking(booking.getBookingId(), currentUser);
            booking.setQrToken(qrToken);
            booking.setStatus(Booking.Status.CONFIRMED);
            loadBookings();
            loadMatches();
            showQRPassDialog(booking, qrToken);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to confirm booking: " + ex.getMessage());
        }
    }

    private void showSelectedBookingQrToken() {
        Booking booking = getSelectedBooking();
        if (booking == null) {
            return;
        }
        if (booking.getQrToken() == null || booking.getQrToken().isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "No QR token has been generated for this booking yet.\nThe tutor must confirm the booking first.",
                    "QR Token Unavailable",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        showQRPassDialog(booking, booking.getQrToken());
    }

    private void showQRPassDialog(Booking booking, String qrToken) {
        JDialog dialog = new JDialog(this, "QR Attendance Pass — Booking #" + booking.getBookingId(), true);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        String headerText = String.format(
                "<html><center><b>%s</b><br>Booking #%d  |  Status: %s</center></html>",
                booking.getSkillTitle() != null ? booking.getSkillTitle() : ("Skill " + booking.getSkillId()),
                booking.getBookingId(),
                booking.getStatus()
        );
        content.add(new JLabel(headerText, SwingConstants.CENTER), BorderLayout.NORTH);

        try {
            BufferedImage qrImage = QRCodeUtil.generateQRCodeImage(qrToken, 240, 240);
            JLabel qrLabel = new JLabel(new ImageIcon(qrImage), SwingConstants.CENTER);
            qrLabel.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
            content.add(qrLabel, BorderLayout.CENTER);
        } catch (WriterException ex) {
            content.add(new JLabel("Failed to render QR code: " + ex.getMessage(), SwingConstants.CENTER),
                    BorderLayout.CENTER);
        }

        JTextField tokenField = new JTextField(qrToken, 28);
        tokenField.setEditable(false);
        tokenField.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(tokenField, BorderLayout.SOUTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton savePngBtn = new JButton("Save QR as PNG");
        JButton closeBtn = new JButton("Close");
        buttons.add(savePngBtn);
        buttons.add(closeBtn);

        savePngBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Save QR Attendance Pass");
            chooser.setSelectedFile(new File("SkillLedger_QR_Booking_" + booking.getBookingId() + ".png"));
            chooser.setFileFilter(new FileNameExtensionFilter("PNG Images (*.png)", "png"));
            if (chooser.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                if (!file.getName().toLowerCase().endsWith(".png")) {
                    file = new File(file.getParentFile(), file.getName() + ".png");
                }
                try {
                    QRCodeUtil.saveQRCodePng(qrToken, file.toPath(), 320);
                    JOptionPane.showMessageDialog(dialog, "QR image saved to:\n" + file.getAbsolutePath());
                } catch (WriterException | IOException ex) {
                    showError("Failed to save QR PNG: " + ex.getMessage());
                }
            }
        });
        closeBtn.addActionListener(e -> dialog.dispose());

        dialog.add(content, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void completeSelectedBooking() {
        Booking booking = getSelectedBooking();
        if (booking == null) {
            return;
        }
        if (booking.getStatus() != Booking.Status.CONFIRMED) {
            showError("Only CONFIRMED bookings can be verified and completed.");
            return;
        }

        JTextField tokenInput = new JTextField(24);
        JButton scanBtn = new JButton("Scan QR from PNG...");
        JComboBox<String> ratingBox = new JComboBox<>(new String[]{"5.0", "4.5", "4.0", "3.5", "3.0", "2.0", "1.0"});

        scanBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Select QR Code PNG Image");
            chooser.setFileFilter(new FileNameExtensionFilter("PNG / Image Files", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    String decoded = QRCodeUtil.decodeQRCodeImage(chooser.getSelectedFile());
                    tokenInput.setText(decoded);
                } catch (NotFoundException ex) {
                    showError("No readable QR code found in the selected image.");
                } catch (IOException ex) {
                    showError("Failed to read image: " + ex.getMessage());
                }
            }
        });

        JPanel tokenRow = new JPanel(new BorderLayout(6, 0));
        tokenRow.add(tokenInput, BorderLayout.CENTER);
        tokenRow.add(scanBtn, BorderLayout.EAST);

        JPanel panel = new JPanel(new GridLayout(4, 1, 4, 6));
        panel.add(new JLabel("Enter or scan QR Token for Booking #" + booking.getBookingId() + ":"));
        panel.add(tokenRow);
        panel.add(new JLabel("Rate Tutor (1.0 - 5.0):"));
        panel.add(ratingBox);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Verify QR & Release Escrow",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String enteredToken = tokenInput.getText();
            BigDecimal rating = new BigDecimal(String.valueOf(ratingBox.getSelectedItem()));
            if (controller.completeBooking(booking.getBookingId(), enteredToken, rating, currentUser)) {
                JOptionPane.showMessageDialog(
                        this,
                        "Attendance verified! Escrow credits (" + booking.getCalculatedCredits()
                                + ") released to tutor and reputation updated.",
                        "Session Completed",
                        JOptionPane.INFORMATION_MESSAGE
                );
                refreshAfterFinancialChange(true);
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to complete booking: " + ex.getMessage());
        }
    }

    private void cancelSelectedBooking() {
        Booking booking = getSelectedBooking();
        if (booking == null) {
            return;
        }
        if (booking.getStatus() != Booking.Status.PENDING && booking.getStatus() != Booking.Status.CONFIRMED) {
            showError("Only PENDING or CONFIRMED bookings can be cancelled.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Cancel Booking #" + booking.getBookingId() + " and refund "
                        + booking.getCalculatedCredits() + " escrowed credits to the learner?",
                "Confirm Cancel & Refund",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (controller.cancelBooking(booking.getBookingId(), currentUser)) {
                JOptionPane.showMessageDialog(
                        this,
                        "Booking cancelled and " + booking.getCalculatedCredits()
                                + " credits refunded to available balance.",
                        "Refund Completed",
                        JOptionPane.INFORMATION_MESSAGE
                );
                refreshAfterFinancialChange(false);
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to cancel booking: " + ex.getMessage());
        }
    }

    private void refreshAfterFinancialChange(boolean refreshSkills) {
        refreshCurrentUserHeader();
        loadBookings();
        loadMatches();
        if (currentUser.canManageAllUsers()) {
            loadLedgerByInput();
            loadUsers();
        } else {
            loadLedgerForUser(currentUser.getUserId());
        }
        if (refreshSkills) {
            loadSkills();
        }
        refreshAnalytics();
    }

    private void refreshAnalytics() {
        try {
            List<Skill> activeSkills = controller.getActiveSkills();
            List<Booking> bookings = currentUser.canManageAllUsers()
                    ? controller.getAllBookings()
                    : controller.getBookingsByUser(currentUser.getUserId());
            List<CreditTransaction> txs = currentUser.canManageAllUsers()
                    ? controller.getAllTransactions(currentUser)
                    : controller.getTransactionsByUser(currentUser.getUserId());

            int completed = 0;
            for (Booking b : bookings) {
                if (b.getStatus() == Booking.Status.COMPLETED) {
                    completed++;
                }
            }
            BigDecimal earned = BigDecimal.ZERO;
            BigDecimal spent = BigDecimal.ZERO;
            for (CreditTransaction tx : txs) {
                if (tx.getAmount() == null) {
                    continue;
                }
                if (tx.getTransactionType() == CreditTransaction.TransactionType.EARN) {
                    earned = earned.add(tx.getAmount());
                } else if (tx.getTransactionType() == CreditTransaction.TransactionType.SPEND) {
                    spent = spent.add(tx.getAmount());
                }
            }

            kpiActiveSkillsValue.setText(String.valueOf(activeSkills.size()));
            kpiCompletedSessionsValue.setText(String.valueOf(completed));
            kpiCreditsEarnedValue.setText(earned.toPlainString());
            kpiCreditsSpentValue.setText(spent.toPlainString());

            String barTitle = currentUser.canManageAllUsers()
                    ? "Platform Time-Credits Overview"
                    : "My Time-Credits Breakdown";
            JFreeChart barChart = ChartHelper.createCreditSummaryChart(barTitle, txs);
            JFreeChart pieChart = ChartHelper.createCategoryDistributionChart(
                    "Active Skills by Category",
                    activeSkills
            );

            chartsContainer.removeAll();
            chartsContainer.add(new ChartPanel(barChart));
            chartsContainer.add(new ChartPanel(pieChart));
            chartsContainer.revalidate();
            chartsContainer.repaint();
        } catch (SQLException | SecurityException ex) {
            showError("Failed to refresh analytics: " + ex.getMessage());
        }
    }

    private void exportPdfFromLedger() {
        int targetUserId = currentUser.getUserId();
        if (currentUser.canManageAllUsers()) {
            try {
                targetUserId = Integer.parseInt(ledgerUserIdField.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Please enter a valid numeric User ID to export.");
                return;
            }
        }
        exportTranscriptForUser(targetUserId);
    }

    private void exportTranscriptForUser(int userId) {
        try {
            User targetUser = controller.refreshUser(userId);
            if (targetUser == null) {
                showError("User ID " + userId + " was not found.");
                return;
            }

            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Export Peer-Mentor PDF Transcript");
            chooser.setSelectedFile(new File("SkillLedger_Transcript_" + targetUser.getMatricNo() + ".pdf"));
            chooser.setFileFilter(new FileNameExtensionFilter("PDF Documents (*.pdf)", "pdf"));

            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File outputFile = chooser.getSelectedFile();
            if (!outputFile.getName().toLowerCase().endsWith(".pdf")) {
                outputFile = new File(outputFile.getParentFile(), outputFile.getName() + ".pdf");
            }

            List<Skill> userSkills = controller.getSkillsByTutor(userId);
            List<Booking> userBookings = controller.getBookingsByUser(userId);
            List<CreditTransaction> userTxs = controller.getTransactionsByUser(userId);

            PDFExporter.exportPeerMentorTranscript(targetUser, userSkills, userBookings, userTxs, outputFile);
            JOptionPane.showMessageDialog(
                    this,
                    "PDF Peer-Mentor Transcript exported successfully to:\n" + outputFile.getAbsolutePath(),
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException ex) {
            showError("Failed to export PDF: " + ex.getMessage());
        } catch (SQLException ex) {
            showError("Database error while exporting PDF: " + ex.getMessage());
        }
    }

    private void loadLedgerByInput() {
        try {
            int userId = Integer.parseInt(ledgerUserIdField.getText().trim());
            loadLedgerForUser(userId);
        } catch (NumberFormatException ex) {
            showError("Please enter a valid numeric User ID.");
        }
    }

    private void loadLedgerForUser(int userId) {
        try {
            List<CreditTransaction> txs = controller.getTransactionsByUser(userId);
            ledgerTableModel.setRowCount(0);
            for (CreditTransaction tx : txs) {
                ledgerTableModel.addRow(new Object[]{
                        tx.getTransactionId(),
                        tx.getUserId(),
                        tx.getBookingId() == null ? "N/A" : tx.getBookingId(),
                        tx.getTransactionType(),
                        tx.getAmount(),
                        tx.getRemarks(),
                        formatDateTime(tx.getCreatedAt())
                });
            }
        } catch (SQLException ex) {
            showError("Failed to load ledger: " + ex.getMessage());
        }
    }

    private void loadUsers() {
        try {
            displayedUsers = controller.searchUsers(
                    userKeywordField.getText(),
                    userShowDeletedBox.isSelected(),
                    currentUser
            );
            userTableModel.setRowCount(0);
            for (User u : displayedUsers) {
                userTableModel.addRow(new Object[]{
                        u.getUserId(),
                        u.getFullName(),
                        u.getMatricNo(),
                        u.getEmail(),
                        u.getRole(),
                        u.getAvailableCredits(),
                        u.getEscrowCredits(),
                        u.getTutorTier(),
                        u.isDeleted() ? "Deleted" : "Active"
                });
            }
        } catch (SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to load users: " + ex.getMessage());
        }
    }

    private User getSelectedUser() {
        int row = userTable.getSelectedRow();
        if (row < 0 || row >= displayedUsers.size()) {
            JOptionPane.showMessageDialog(this, "Please select a user first.", "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return displayedUsers.get(row);
    }

    private void softDeleteSelectedUser() {
        User target = getSelectedUser();
        if (target == null) {
            return;
        }
        if (target.isDeleted()) {
            JOptionPane.showMessageDialog(this, "This user account is already deleted.", "Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Soft-delete user \"" + target.getFullName() + "\" (" + target.getMatricNo() + ")?",
                "Confirm Soft Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (controller.softDeleteUser(target.getUserId(), currentUser)) {
                JOptionPane.showMessageDialog(this, "User account soft-deleted.");
                loadUsers();
            }
        } catch (IllegalArgumentException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to soft-delete user: " + ex.getMessage());
        }
    }

    private void restoreSelectedUser() {
        User target = getSelectedUser();
        if (target == null) {
            return;
        }
        if (!target.isDeleted()) {
            JOptionPane.showMessageDialog(this, "This user account is already active.", "Info",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            if (controller.restoreUser(target.getUserId(), currentUser)) {
                JOptionPane.showMessageDialog(this, "User account restored.");
                loadUsers();
            }
        } catch (SecurityException ex) {
            showError(ex.getMessage());
        } catch (SQLException ex) {
            showError("Failed to restore user: " + ex.getMessage());
        }
    }

    private static DefaultTableModel createReadOnlyTableModel(Object... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static void configureTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getTableHeader().setReorderingAllowed(false);
    }

    private static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "N/A" : dt.format(DATE_TIME_FORMAT);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
