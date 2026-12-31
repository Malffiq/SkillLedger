package view;

import controller.SkillLedgerController;
import model.Booking;
import model.Skill;
import model.User;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

/**
 * Modal dialog for booking a tutoring session with live weighted Time-Credit calculation
 * and escrow balance checking.
 */
public class BookSkillDialog extends JDialog {

    private static final String[] DURATION_OPTIONS = {
            "0.50", "1.00", "1.50", "2.00", "2.50", "3.00", "4.00"
    };

    private boolean booked = false;

    public BookSkillDialog(Frame owner, SkillLedgerController controller, User learner, Skill skill) {
        super(owner, "Book Tutoring Session", true);
        setSize(520, 390);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        String tutorText = (skill.getTutorName() != null ? skill.getTutorName() : ("ID " + skill.getTutorId()))
                + " (" + (skill.getTutorTier() != null ? skill.getTutorTier() : User.TutorTier.BRONZE) + ")";

        Calendar defaultCal = Calendar.getInstance();
        defaultCal.add(Calendar.DAY_OF_MONTH, 1);
        defaultCal.add(Calendar.HOUR_OF_DAY, 1);
        defaultCal.set(Calendar.MINUTE, 0);
        defaultCal.set(Calendar.SECOND, 0);
        defaultCal.set(Calendar.MILLISECOND, 0);

        JSpinner dateTimeSpinner = new JSpinner(new SpinnerDateModel(defaultCal.getTime(), null, null, Calendar.HOUR_OF_DAY));
        JSpinner.DateEditor editor = new JSpinner.DateEditor(dateTimeSpinner, "yyyy-MM-dd HH:mm");
        dateTimeSpinner.setEditor(editor);

        JComboBox<String> durationBox = new JComboBox<>(DURATION_OPTIONS);
        durationBox.setSelectedItem("1.00");

        JLabel formulaLabel = new JLabel();
        formulaLabel.setFont(formulaLabel.getFont().deriveFont(Font.PLAIN, 12f));

        JLabel totalLabel = new JLabel();
        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD, 13f));

        JLabel warningLabel = new JLabel(" ");
        warningLabel.setForeground(new Color(180, 35, 24));
        warningLabel.setFont(warningLabel.getFont().deriveFont(Font.BOLD, 11.5f));

        JButton cancelButton = new JButton("Cancel");
        JButton bookButton = new JButton("Book & Hold Credits");

        int row = 0;
        addReadOnlyRow(form, gbc, row++, "Skill:", skill.getTitle());
        addReadOnlyRow(form, gbc, row++, "Tutor:", tutorText);
        addReadOnlyRow(form, gbc, row++, "Difficulty / Rate:",
                skill.getDifficulty() + "  |  " + skill.getBaseCreditRate() + " credits/hr");
        addReadOnlyRow(form, gbc, row++, "Your Available Credits:",
                learner.getAvailableCredits().toPlainString() + " credits");

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel("Session Date & Time:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(dateTimeSpinner, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel("Duration (hours):"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(durationBox, gbc);
        row++;

        JPanel calcPanel = new JPanel(new GridLayout(3, 1, 2, 4));
        calcPanel.setBorder(BorderFactory.createTitledBorder("Weighted Time-Credit Calculation"));
        calcPanel.add(formulaLabel);
        calcPanel.add(totalLabel);
        calcPanel.add(warningLabel);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.insets = new Insets(10, 4, 4, 4);
        form.add(calcPanel, gbc);

        Runnable updatePreview = () -> {
            BigDecimal duration = new BigDecimal(String.valueOf(durationBox.getSelectedItem()));
            String explanation = controller.explainSessionCredits(skill, duration);
            BigDecimal total = controller.calculateSessionCredits(skill, duration);
            formulaLabel.setText(explanation);
            totalLabel.setText("Total to Hold in Escrow: " + total.toPlainString() + " credits");

            boolean sufficient = learner.getAvailableCredits().compareTo(total) >= 0;
            if (sufficient) {
                warningLabel.setText("Credits will be locked safely in escrow until QR attendance verification.");
                warningLabel.setForeground(new Color(22, 101, 52));
                bookButton.setEnabled(true);
            } else {
                warningLabel.setText("Insufficient available credits! Need " + total.toPlainString()
                        + ", have " + learner.getAvailableCredits().toPlainString() + ".");
                warningLabel.setForeground(new Color(180, 35, 24));
                bookButton.setEnabled(false);
            }
        };

        durationBox.addActionListener(e -> updatePreview.run());
        updatePreview.run();

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        buttonBar.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 12));
        buttonBar.add(cancelButton);
        buttonBar.add(bookButton);

        cancelButton.addActionListener(e -> dispose());
        bookButton.addActionListener(e -> {
            try {
                Date selectedDate = (Date) dateTimeSpinner.getValue();
                LocalDateTime sessionDateTime = LocalDateTime.ofInstant(
                        selectedDate.toInstant(),
                        ZoneId.systemDefault()
                );
                BigDecimal duration = new BigDecimal(String.valueOf(durationBox.getSelectedItem()));

                Booking created = controller.createBooking(skill.getSkillId(), learner, sessionDateTime, duration);
                booked = true;
                JOptionPane.showMessageDialog(
                        this,
                        String.format(
                                "Booking #%d created!\n%s credits are now held in escrow.\nStatus: %s",
                                created.getBookingId(),
                                created.getCalculatedCredits().toPlainString(),
                                created.getStatus()
                        ),
                        "Booking Confirmed (Escrow Hold)",
                        JOptionPane.INFORMATION_MESSAGE
                );
                dispose();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Database error: " + ex.getMessage());
            }
        });

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttonBar, BorderLayout.SOUTH);
    }

    public boolean isBooked() {
        return booked;
    }

    private void addReadOnlyRow(JPanel panel, GridBagConstraints gbc, int row, String label, String value) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD));
        panel.add(valueLabel, gbc);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Booking Error", JOptionPane.ERROR_MESSAGE);
    }
}
