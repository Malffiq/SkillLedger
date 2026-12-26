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
 * Coordinates SkillLedger business operations by delegating persistence to DAO classes.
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

    public List<Skill> getActiveSkills() throws SQLException {
        return skillDAO.findActiveSkills();
    }

    public List<Booking> getAllBookings() throws SQLException {
        return bookingDAO.findAllBookings();
    }

    public List<Booking> getBookingsByUser(int userId) throws SQLException {
        return bookingDAO.findBookingsByUser(userId);
    }

    public List<CreditTransaction> getTransactionsByUser(int userId) throws SQLException {
        return transactionDAO.findByUserId(userId);
    }

    public boolean addSkill(Skill skill) throws SQLException {
        if (skill == null) {
            throw new IllegalArgumentException("Skill cannot be null.");
        }
        if (skill.getTitle() == null || skill.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Skill title is required.");
        }
        if (skill.getCategory() == null || skill.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Skill category is required.");
        }
        if (skill.getBaseCreditRate() == null || skill.getBaseCreditRate().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Base credit rate must be greater than zero.");
        }
        return skillDAO.addSkill(skill);
    }
}
