package controller;

import dao.BookingDAO;
import dao.SkillDAO;
import dao.TransactionDAO;
import dao.UserDAO;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Coordinates SkillLedger business operations, validation, and role-based authorization
 * by delegating persistence to DAO classes.
 */
public class SkillLedgerController {

    private final UserDAO userDAO;
    private final SkillDAO skillDAO;
    private final BookingDAO bookingDAO;
    private final TransactionDAO transactionDAO;

    public SkillLedgerController() {
        this.userDAO = new UserDAO();
        this.skillDAO = new SkillDAO();
        this.bookingDAO = new BookingDAO();
        this.transactionDAO = new TransactionDAO();
    }

    public List<User> getActiveUsers() throws SQLException {
        return userDAO.findActiveUsers();
    }

    public List<User> searchUsers(String keyword, boolean includeDeleted, User requester) throws SQLException {
        requireAdmin(requester, "Only administrators can manage user accounts.");
        return userDAO.searchUsers(keyword, includeDeleted);
    }

    public boolean softDeleteUser(int targetUserId, User requester) throws SQLException {
        requireAdmin(requester, "Only administrators can delete user accounts.");
        if (targetUserId == requester.getUserId()) {
            throw new IllegalArgumentException("You cannot delete your own account.");
        }
        return userDAO.softDeleteUser(targetUserId);
    }

    public boolean restoreUser(int targetUserId, User requester) throws SQLException {
        requireAdmin(requester, "Only administrators can restore user accounts.");
        return userDAO.restoreUser(targetUserId);
    }

    public List<Skill> getActiveSkills() throws SQLException {
        return skillDAO.findActiveSkills();
    }

    public List<Skill> searchSkills(String keyword, String category, Skill.Difficulty difficulty,
                                    User.TutorTier tutorTier, boolean includeDeleted, User requester)
            throws SQLException {
        boolean allowDeleted = requester != null && requester.canManageAllUsers() && includeDeleted;
        return skillDAO.searchSkills(keyword, category, difficulty, tutorTier, allowDeleted);
    }

    public List<String> getSkillCategories() throws SQLException {
        return skillDAO.findDistinctCategories();
    }

    public boolean addSkill(Skill skill) throws SQLException {
        validateSkill(skill);
        return skillDAO.addSkill(skill);
    }

    public boolean updateSkill(Skill skill, User requester) throws SQLException {
        validateSkill(skill);
        if (requester == null) {
            throw new SecurityException("Authentication is required to edit a skill.");
        }
        Skill existing = skillDAO.findById(skill.getSkillId());
        if (existing == null || existing.isDeleted()) {
            throw new IllegalArgumentException("Skill listing was not found or has been deleted.");
        }
        if (!requester.canManageAllUsers() && existing.getTutorId() != requester.getUserId()) {
            throw new SecurityException("You can only edit your own skill listings.");
        }
        return skillDAO.updateSkill(skill);
    }

    public boolean softDeleteSkill(int skillId, User requester) throws SQLException {
        if (requester == null) {
            throw new SecurityException("Authentication is required to delete a skill.");
        }
        Skill existing = skillDAO.findById(skillId);
        if (existing == null || existing.isDeleted()) {
            throw new IllegalArgumentException("Skill listing was not found or is already deleted.");
        }
        if (!requester.canManageAllUsers() && existing.getTutorId() != requester.getUserId()) {
            throw new SecurityException("You can only delete your own skill listings.");
        }
        return skillDAO.softDeleteSkill(skillId);
    }

    public boolean restoreSkill(int skillId, User requester) throws SQLException {
        requireAdmin(requester, "Only administrators can restore deleted skill listings.");
        return skillDAO.restoreSkill(skillId);
    }

    public List<Booking> getAllBookings() throws SQLException {
        return bookingDAO.findAllBookings();
    }

    public List<Booking> getBookingsByUser(int userId) throws SQLException {
        return bookingDAO.findBookingsByUser(userId);
    }

    public List<Booking> searchBookings(User requester, String keyword, Booking.Status status) throws SQLException {
        Integer userIdFilter = (requester != null && requester.canManageAllUsers())
                ? null
                : requester.getUserId();
        return bookingDAO.searchBookings(userIdFilter, keyword, status);
    }

    public List<CreditTransaction> getTransactionsByUser(int userId) throws SQLException {
        return transactionDAO.findByUserId(userId);
    }

    private void validateSkill(Skill skill) {
        if (skill == null) {
            throw new IllegalArgumentException("Skill cannot be null.");
        }
        if (skill.getTitle() == null || skill.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Skill title is required.");
        }
        if (skill.getCategory() == null || skill.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Skill category is required.");
        }
        if (skill.getDifficulty() == null) {
            throw new IllegalArgumentException("Skill difficulty is required.");
        }
        if (skill.getBaseCreditRate() == null || skill.getBaseCreditRate().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Base credit rate must be greater than zero.");
        }
    }

    private void requireAdmin(User requester, String message) {
        if (requester == null || !requester.canManageAllUsers()) {
            throw new SecurityException(message);
        }
    }
}
