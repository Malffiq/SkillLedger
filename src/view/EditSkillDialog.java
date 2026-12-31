package view;

import controller.SkillLedgerController;
import model.Skill;
import model.User;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Modal dialog for creating a new skill listing or editing an existing one.
 */
public class EditSkillDialog extends JDialog {

    private static final String[] DEFAULT_CATEGORIES = {
            "Programming & Software",
            "Mathematics & Engineering",
            "Multimedia & Design",
            "Networking & Security",
            "Language & Communication"
    };

    private boolean saved = false;

    public EditSkillDialog(Frame owner, SkillLedgerController controller, User currentUser,
                           Skill existingSkill, List<String> categories) {
        super(owner, existingSkill == null ? "Add New Skill" : "Edit Skill Listing", true);
        setSize(470, 390);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        JTextField tutorIdField = new JTextField(String.valueOf(currentUser.getUserId()), 22);
        JTextField titleField = new JTextField(existingSkill == null ? "" : existingSkill.getTitle(), 22);
        JTextArea descArea = new JTextArea(
                existingSkill == null || existingSkill.getDescription() == null ? "" : existingSkill.getDescription(),
                3, 22
        );
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        JScrollPane descScroll = new JScrollPane(descArea);

        Set<String> categoryOptions = new LinkedHashSet<>();
        for (String cat : DEFAULT_CATEGORIES) {
            categoryOptions.add(cat);
        }
        if (categories != null) {
            for (String cat : categories) {
                if (cat != null && !cat.trim().isEmpty()) {
                    categoryOptions.add(cat.trim());
                }
            }
        }
        if (existingSkill != null && existingSkill.getCategory() != null) {
            categoryOptions.add(existingSkill.getCategory().trim());
        }

        JComboBox<String> categoryBox = new JComboBox<>(categoryOptions.toArray(new String[0]));
        categoryBox.setEditable(true);
        if (existingSkill != null && existingSkill.getCategory() != null) {
            categoryBox.setSelectedItem(existingSkill.getCategory());
        }

        JComboBox<Skill.Difficulty> difficultyBox = new JComboBox<>(Skill.Difficulty.values());
        if (existingSkill != null && existingSkill.getDifficulty() != null) {
            difficultyBox.setSelectedItem(existingSkill.getDifficulty());
        }

        JTextField rateField = new JTextField(
                existingSkill == null ? "2.00" : existingSkill.getBaseCreditRate().toPlainString(),
                22
        );

        int row = 0;
        if (existingSkill == null && currentUser.canManageAllUsers()) {
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0;
            form.add(new JLabel("Tutor User ID:"), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1;
            form.add(tutorIdField, gbc);
            row++;
        } else if (existingSkill != null) {
            gbc.gridx = 0;
            gbc.gridy = row;
            gbc.weightx = 0;
            form.add(new JLabel("Tutor:"), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1;
            String tutorLabel = (existingSkill.getTutorName() != null ? existingSkill.getTutorName() : "User")
                    + " (ID: " + existingSkill.getTutorId() + ")";
            form.add(new JLabel(tutorLabel), gbc);
            row++;
        }

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel("Skill Title:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(titleField, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Description:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.BOTH;
        form.add(descScroll, gbc);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel("Category:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(categoryBox, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel("Difficulty:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(difficultyBox, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel("Base Credit Rate (per hr):"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(rateField, gbc);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        buttonBar.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 12));
        JButton cancelButton = new JButton("Cancel");
        JButton saveButton = new JButton(existingSkill == null ? "Save Skill" : "Update Skill");
        buttonBar.add(cancelButton);
        buttonBar.add(saveButton);

        cancelButton.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> {
            try {
                String title = titleField.getText().trim();
                String description = descArea.getText().trim();
                Object selectedCat = categoryBox.getEditor().getItem();
                String category = selectedCat == null ? "" : selectedCat.toString().trim();
                Skill.Difficulty difficulty = (Skill.Difficulty) difficultyBox.getSelectedItem();
                BigDecimal rate = new BigDecimal(rateField.getText().trim());

                if (existingSkill == null) {
                    int tutorId = currentUser.canManageAllUsers()
                            ? Integer.parseInt(tutorIdField.getText().trim())
                            : currentUser.getUserId();
                    Skill newSkill = new Skill(tutorId, title, description, category, difficulty, rate);
                    if (controller.addSkill(newSkill)) {
                        saved = true;
                        JOptionPane.showMessageDialog(this, "Skill listing added successfully!");
                        dispose();
                    }
                } else {
                    Skill updated = new Skill();
                    updated.setSkillId(existingSkill.getSkillId());
                    updated.setTutorId(existingSkill.getTutorId());
                    updated.setTitle(title);
                    updated.setDescription(description);
                    updated.setCategory(category);
                    updated.setDifficulty(difficulty);
                    updated.setBaseCreditRate(rate);
                    if (controller.updateSkill(updated, currentUser)) {
                        saved = true;
                        JOptionPane.showMessageDialog(this, "Skill listing updated successfully!");
                        dispose();
                    }
                }
            } catch (NumberFormatException ex) {
                showError("Please enter valid numeric values for Tutor ID and Credit Rate.");
            } catch (IllegalArgumentException | SecurityException ex) {
                showError(ex.getMessage());
            } catch (SQLException ex) {
                showError("Database error: " + ex.getMessage());
            }
        });

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttonBar, BorderLayout.SOUTH);
    }

    public boolean isSaved() {
        return saved;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Validation / Save Error", JOptionPane.ERROR_MESSAGE);
    }
}
