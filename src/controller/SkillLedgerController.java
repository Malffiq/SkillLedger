package controller;

import dao.BookingDAO;
import dao.SkillDAO;
import dao.TransactionDAO;
import dao.UserDAO;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.SwapMatch;
import model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Coordinates SkillLedger business operations, weighted credit calculation,
 * atomic escrow booking lifecycle, validation, and role-based authorization.
 */
public class SkillLedgerController {

    private static final BigDecimal MAX_DURATION_HOURS = new BigDecimal("8.00");
    private static final BigDecimal MIN_RATING = new BigDecimal("1.00");
    private static final BigDecimal MAX_RATING = new BigDecimal("5.00");

    private final UserDAO userDAO;
    private final SkillDAO skillDAO;
    private final BookingDAO bookingDAO;
    private final TransactionDAO transactionDAO;
    private final CreditPricingStrategy pricingStrategy;
    private final MatchmakingEngine matchmakingEngine;

    public SkillLedgerController() {
        this.userDAO = new UserDAO();
        this.skillDAO = new SkillDAO();
        this.bookingDAO = new BookingDAO();
        this.transactionDAO = new TransactionDAO();
        this.pricingStrategy = new WeightedCreditCalculator();
        this.matchmakingEngine = new MatchmakingEngine();
    }

    public CreditPricingStrategy getPricingStrategy() {
        return pricingStrategy;
    }

    public User refreshUser(int userId) throws SQLException {
        return userDAO.findById(userId);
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

    public BigDecimal calculateSessionCredits(Skill skill, BigDecimal durationHours) {
        User.TutorTier tier = (skill != null && skill.getTutorTier() != null)
                ? skill.getTutorTier()
                : User.TutorTier.BRONZE;
        return pricingStrategy.calculateSessionCredits(skill, tier, durationHours);
    }

    public String explainSessionCredits(Skill skill, BigDecimal durationHours) {
        User.TutorTier tier = (skill != null && skill.getTutorTier() != null)
                ? skill.getTutorTier()
                : User.TutorTier.BRONZE;
        return pricingStrategy.explainCalculation(skill, tier, durationHours);
    }

    public Booking createBooking(int skillId, User learner, LocalDateTime sessionDatetime, BigDecimal durationHours)
            throws SQLException {
        if (learner == null) {
            throw new IllegalArgumentException("Learner account is required.");
        }
        if (sessionDatetime == null || !sessionDatetime.isAfter(LocalDateTime.now().minusMinutes(5))) {
            throw new IllegalArgumentException("Session date/time must be in the future.");
        }
        if (durationHours == null
                || durationHours.compareTo(BigDecimal.ZERO) <= 0
                || durationHours.compareTo(MAX_DURATION_HOURS) > 0) {
            throw new IllegalArgumentException("Duration must be between 0.01 and 8.00 hours.");
        }

        Skill skill = skillDAO.findById(skillId);
        if (skill == null || skill.isDeleted()) {
            throw new IllegalArgumentException("Selected skill listing is unavailable or deleted.");
        }
        if (skill.getTutorId() == learner.getUserId()) {
            throw new IllegalArgumentException("You cannot book your own skill listing.");
        }

        BigDecimal calculatedCredits = pricingStrategy.calculateSessionCredits(
                skill,
                skill.getTutorTier() != null ? skill.getTutorTier() : User.TutorTier.BRONZE,
                durationHours
        );

        Booking booking = new Booking(
                skill.getSkillId(),
                learner.getUserId(),
                skill.getTutorId(),
                sessionDatetime,
                durationHours,
                calculatedCredits
        );
        return bookingDAO.createBookingWithEscrowHold(booking, skill.getTitle());
    }

    public String confirmBooking(int bookingId, User requester) throws SQLException {
        if (requester == null) {
            throw new SecurityException("Authentication is required to confirm a booking.");
        }
        Booking booking = bookingDAO.findById(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found.");
        }
        if (booking.getStatus() != Booking.Status.PENDING) {
            throw new IllegalStateException("Only PENDING bookings can be confirmed.");
        }
        if (!requester.canManageAllUsers() && booking.getTutorId() != requester.getUserId()) {
            throw new SecurityException("Only the assigned tutor or an admin can confirm this booking.");
        }

        String qrToken = "QR-SL-"
                + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + bookingId
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        if (!bookingDAO.confirmBooking(bookingId, qrToken)) {
            throw new IllegalStateException("Booking could not be confirmed (status may have changed).");
        }
        return qrToken;
    }

    public boolean completeBooking(int bookingId, String qrToken, BigDecimal tutorRating, User requester)
            throws SQLException {
        if (requester == null) {
            throw new SecurityException("Authentication is required to complete a booking.");
        }
        Booking booking = bookingDAO.findById(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found.");
        }
        if (booking.getStatus() != Booking.Status.CONFIRMED) {
            throw new IllegalStateException("Only CONFIRMED bookings can be verified and completed.");
        }
        boolean isParticipant = booking.getLearnerId() == requester.getUserId()
                || booking.getTutorId() == requester.getUserId();
        if (!requester.canManageAllUsers() && !isParticipant) {
            throw new SecurityException("Only a session participant or an admin can complete this booking.");
        }
        if (qrToken == null || qrToken.trim().isEmpty()) {
            throw new IllegalArgumentException("QR verification token is required.");
        }
        if (tutorRating != null
                && (tutorRating.compareTo(MIN_RATING) < 0 || tutorRating.compareTo(MAX_RATING) > 0)) {
            throw new IllegalArgumentException("Tutor rating must be between 1.00 and 5.00.");
        }

        return bookingDAO.completeBookingAndReleaseEscrow(bookingId, qrToken.trim(), tutorRating);
    }

    public boolean cancelBooking(int bookingId, User requester) throws SQLException {
        if (requester == null) {
            throw new SecurityException("Authentication is required to cancel a booking.");
        }
        Booking booking = bookingDAO.findById(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found.");
        }
        if (booking.getStatus() != Booking.Status.PENDING && booking.getStatus() != Booking.Status.CONFIRMED) {
            throw new IllegalStateException("Only PENDING or CONFIRMED bookings can be cancelled.");
        }
        boolean isParticipant = booking.getLearnerId() == requester.getUserId()
                || booking.getTutorId() == requester.getUserId();
        if (!requester.canManageAllUsers() && !isParticipant) {
            throw new SecurityException("Only a session participant or an admin can cancel this booking.");
        }

        return bookingDAO.cancelBookingAndRefundEscrow(bookingId);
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

    public List<CreditTransaction> getAllTransactions(User requester) throws SQLException {
        requireAdmin(requester, "Only administrators can view platform-wide credit transactions.");
        return transactionDAO.findAllTransactions();
    }

    public List<SwapMatch> getRecommendedMatches(User currentUser) throws SQLException {
        if (currentUser == null) {
            throw new IllegalArgumentException("User is required for matchmaking.");
        }
        List<Skill> activeSkills = skillDAO.findActiveSkills();
        List<Booking> userBookings = bookingDAO.findBookingsByUser(currentUser.getUserId());
        return matchmakingEngine.findMatches(currentUser, activeSkills, userBookings);
    }

    public List<Skill> getSkillsByTutor(int tutorId) throws SQLException {
        List<Skill> tutorSkills = new ArrayList<>();
        for (Skill s : skillDAO.findActiveSkills()) {
            if (s.getTutorId() == tutorId) {
                tutorSkills.add(s);
            }
        }
        return tutorSkills;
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
