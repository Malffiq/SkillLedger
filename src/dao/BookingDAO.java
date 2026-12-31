package dao;

import model.Booking;
import model.CreditTransaction;
import model.User;
import util.DBConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for tutoring session bookings, atomic escrow credit handling,
 * and tutor reputation/tier progression.
 */
public class BookingDAO {

    private static final String BASE_SELECT =
            "SELECT b.booking_id, b.skill_id, b.learner_id, b.tutor_id, b.session_datetime, " +
            "b.duration_hours, b.calculated_credits, b.status, b.qr_token, b.is_qr_verified, b.created_at, " +
            "s.title AS skill_title, l.full_name AS learner_name, t.full_name AS tutor_name " +
            "FROM bookings b " +
            "INNER JOIN skills s ON b.skill_id = s.skill_id " +
            "INNER JOIN users l ON b.learner_id = l.user_id " +
            "INNER JOIN users t ON b.tutor_id = t.user_id ";

    public List<Booking> findAllBookings() throws SQLException {
        return searchBookings(null, null, null);
    }

    public List<Booking> findBookingsByUser(int userId) throws SQLException {
        return searchBookings(userId, null, null);
    }

    public Booking findById(int bookingId) throws SQLException {
        String sql = BASE_SELECT + "WHERE b.booking_id = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Booking> searchBookings(Integer userIdFilter, String keyword, Booking.Status status)
            throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (userIdFilter != null) {
            sql.append(" AND (b.learner_id = ? OR b.tutor_id = ?)");
            params.add(userIdFilter);
            params.add(userIdFilter);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(s.title) LIKE ? OR LOWER(l.full_name) LIKE ? OR LOWER(t.full_name) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (status != null) {
            sql.append(" AND b.status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY b.session_datetime DESC, b.booking_id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bookings.add(mapRow(rs));
                }
            }
        }
        return bookings;
    }

    public Booking createBookingWithEscrowHold(Booking booking, String skillTitle) throws SQLException {
        String lockLearnerSql = "SELECT available_credits, escrow_credits FROM users " +
                "WHERE user_id = ? AND is_deleted = 0 FOR UPDATE";
        String updateLearnerSql = "UPDATE users SET available_credits = available_credits - ?, " +
                "escrow_credits = escrow_credits + ? WHERE user_id = ?";
        String insertBookingSql = "INSERT INTO bookings " +
                "(skill_id, learner_id, tutor_id, session_datetime, duration_hours, calculated_credits, " +
                "status, qr_token, is_qr_verified) VALUES (?, ?, ?, ?, ?, ?, 'PENDING', NULL, 0)";
        String insertTxSql = "INSERT INTO credit_transactions " +
                "(user_id, booking_id, amount, transaction_type, remarks) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal available;
                try (PreparedStatement lockPs = conn.prepareStatement(lockLearnerSql)) {
                    lockPs.setInt(1, booking.getLearnerId());
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Learner account not found or deleted.");
                        }
                        available = rs.getBigDecimal("available_credits");
                    }
                }

                BigDecimal required = booking.getCalculatedCredits();
                if (available.compareTo(required) < 0) {
                    throw new IllegalStateException(
                            "Insufficient available Time-Credits. Available: " + available + ", Required: " + required
                    );
                }

                try (PreparedStatement updPs = conn.prepareStatement(updateLearnerSql)) {
                    updPs.setBigDecimal(1, required);
                    updPs.setBigDecimal(2, required);
                    updPs.setInt(3, booking.getLearnerId());
                    updPs.executeUpdate();
                }

                int generatedBookingId;
                try (PreparedStatement insPs = conn.prepareStatement(insertBookingSql, Statement.RETURN_GENERATED_KEYS)) {
                    insPs.setInt(1, booking.getSkillId());
                    insPs.setInt(2, booking.getLearnerId());
                    insPs.setInt(3, booking.getTutorId());
                    insPs.setTimestamp(4, Timestamp.valueOf(booking.getSessionDatetime()));
                    insPs.setBigDecimal(5, booking.getDurationHours());
                    insPs.setBigDecimal(6, required);
                    insPs.executeUpdate();

                    try (ResultSet keys = insPs.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Creating booking failed: no generated booking ID.");
                        }
                        generatedBookingId = keys.getInt(1);
                    }
                }

                try (PreparedStatement txPs = conn.prepareStatement(insertTxSql)) {
                    txPs.setInt(1, booking.getLearnerId());
                    txPs.setInt(2, generatedBookingId);
                    txPs.setBigDecimal(3, required);
                    txPs.setString(4, CreditTransaction.TransactionType.ESCROW_HOLD.name());
                    txPs.setString(5, "Held in escrow for " + skillTitle);
                    txPs.executeUpdate();
                }

                conn.commit();
                booking.setBookingId(generatedBookingId);
                booking.setStatus(Booking.Status.PENDING);
                booking.setQrToken(null);
                booking.setQrVerified(false);
                booking.setSkillTitle(skillTitle);
                return booking;
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean confirmBooking(int bookingId, String qrToken) throws SQLException {
        String sql = "UPDATE bookings SET status = 'CONFIRMED', qr_token = ? " +
                "WHERE booking_id = ? AND status = 'PENDING'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, qrToken);
            ps.setInt(2, bookingId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean completeBookingAndReleaseEscrow(int bookingId, String providedQrToken, BigDecimal tutorRating)
            throws SQLException {
        String lockBookingSql =
                "SELECT b.booking_id, b.skill_id, b.learner_id, b.tutor_id, b.calculated_credits, " +
                "b.status, b.qr_token, s.title AS skill_title " +
                "FROM bookings b INNER JOIN skills s ON b.skill_id = s.skill_id " +
                "WHERE b.booking_id = ? FOR UPDATE";
        String lockUserSql = "SELECT user_id, escrow_credits, reputation_score FROM users WHERE user_id = ? FOR UPDATE";
        String debitEscrowSql = "UPDATE users SET escrow_credits = escrow_credits - ? WHERE user_id = ?";
        String creditTutorSql = "UPDATE users SET available_credits = available_credits + ? WHERE user_id = ?";
        String completeBookingSql = "UPDATE bookings SET status = 'COMPLETED', is_qr_verified = 1 WHERE booking_id = ?";
        String insertTxSql = "INSERT INTO credit_transactions " +
                "(user_id, booking_id, amount, transaction_type, remarks) VALUES (?, ?, ?, ?, ?)";
        String countCompletedSql = "SELECT COUNT(*) FROM bookings WHERE tutor_id = ? AND status = 'COMPLETED'";
        String updateProgressionSql = "UPDATE users SET reputation_score = ?, tutor_tier = ? WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int learnerId;
                int tutorId;
                BigDecimal credits;
                String statusStr;
                String storedQrToken;
                String skillTitle;

                try (PreparedStatement ps = conn.prepareStatement(lockBookingSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Booking not found.");
                        }
                        learnerId = rs.getInt("learner_id");
                        tutorId = rs.getInt("tutor_id");
                        credits = rs.getBigDecimal("calculated_credits");
                        statusStr = rs.getString("status");
                        storedQrToken = rs.getString("qr_token");
                        skillTitle = rs.getString("skill_title");
                    }
                }

                if (Booking.Status.valueOf(statusStr) != Booking.Status.CONFIRMED) {
                    throw new IllegalStateException("Only CONFIRMED bookings can be verified and completed.");
                }
                if (storedQrToken == null || providedQrToken == null
                        || !storedQrToken.equalsIgnoreCase(providedQrToken.trim())) {
                    throw new IllegalArgumentException("Invalid QR token for this booking.");
                }

                // Lock learner and tutor rows in ascending user_id order to prevent deadlocks
                int firstId = Math.min(learnerId, tutorId);
                int secondId = Math.max(learnerId, tutorId);
                BigDecimal learnerEscrow = BigDecimal.ZERO;
                BigDecimal tutorOldScore = new BigDecimal("5.00");

                try (PreparedStatement lockPs = conn.prepareStatement(lockUserSql)) {
                    lockPs.setInt(1, firstId);
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Participant account not found.");
                        }
                        if (firstId == learnerId) {
                            learnerEscrow = rs.getBigDecimal("escrow_credits");
                        }
                        if (firstId == tutorId) {
                            tutorOldScore = rs.getBigDecimal("reputation_score");
                        }
                    }
                    if (secondId != firstId) {
                        lockPs.setInt(1, secondId);
                        try (ResultSet rs = lockPs.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException("Participant account not found.");
                            }
                            if (secondId == learnerId) {
                                learnerEscrow = rs.getBigDecimal("escrow_credits");
                            }
                            if (secondId == tutorId) {
                                tutorOldScore = rs.getBigDecimal("reputation_score");
                            }
                        }
                    }
                }

                if (learnerEscrow.compareTo(credits) < 0) {
                    throw new IllegalStateException("Escrow balance mismatch for this booking.");
                }

                try (PreparedStatement ps = conn.prepareStatement(debitEscrowSql)) {
                    ps.setBigDecimal(1, credits);
                    ps.setInt(2, learnerId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(creditTutorSql)) {
                    ps.setBigDecimal(1, credits);
                    ps.setInt(2, tutorId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(completeBookingSql)) {
                    ps.setInt(1, bookingId);
                    ps.executeUpdate();
                }

                try (PreparedStatement txPs = conn.prepareStatement(insertTxSql)) {
                    txPs.setInt(1, learnerId);
                    txPs.setInt(2, bookingId);
                    txPs.setBigDecimal(3, credits);
                    txPs.setString(4, CreditTransaction.TransactionType.SPEND.name());
                    txPs.setString(5, "Spent credits on completed " + skillTitle + " session");
                    txPs.executeUpdate();

                    txPs.setInt(1, tutorId);
                    txPs.setInt(2, bookingId);
                    txPs.setBigDecimal(3, credits);
                    txPs.setString(4, CreditTransaction.TransactionType.EARN.name());
                    txPs.setString(5, "Earned credits for completed " + skillTitle + " session");
                    txPs.executeUpdate();
                }

                int completedCount = 0;
                try (PreparedStatement cntPs = conn.prepareStatement(countCompletedSql)) {
                    cntPs.setInt(1, tutorId);
                    try (ResultSet rs = cntPs.executeQuery()) {
                        if (rs.next()) {
                            completedCount = rs.getInt(1);
                        }
                    }
                }

                User.TutorTier newTier = determineTier(completedCount);
                BigDecimal newScore = tutorOldScore;
                if (tutorRating != null) {
                    int prior = Math.max(1, completedCount - 1);
                    newScore = tutorOldScore.multiply(BigDecimal.valueOf(prior))
                            .add(tutorRating)
                            .divide(BigDecimal.valueOf(prior + 1), 2, RoundingMode.HALF_UP);
                    if (newScore.compareTo(new BigDecimal("1.00")) < 0) {
                        newScore = new BigDecimal("1.00");
                    } else if (newScore.compareTo(new BigDecimal("5.00")) > 0) {
                        newScore = new BigDecimal("5.00");
                    }
                }

                try (PreparedStatement progPs = conn.prepareStatement(updateProgressionSql)) {
                    progPs.setBigDecimal(1, newScore);
                    progPs.setString(2, newTier.name());
                    progPs.setInt(3, tutorId);
                    progPs.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean cancelBookingAndRefundEscrow(int bookingId) throws SQLException {
        String lockBookingSql =
                "SELECT b.booking_id, b.learner_id, b.calculated_credits, b.status, s.title AS skill_title " +
                "FROM bookings b INNER JOIN skills s ON b.skill_id = s.skill_id " +
                "WHERE b.booking_id = ? FOR UPDATE";
        String lockLearnerSql = "SELECT escrow_credits FROM users WHERE user_id = ? FOR UPDATE";
        String refundLearnerSql = "UPDATE users SET escrow_credits = escrow_credits - ?, " +
                "available_credits = available_credits + ? WHERE user_id = ?";
        String cancelBookingSql = "UPDATE bookings SET status = 'CANCELLED' WHERE booking_id = ?";
        String insertTxSql = "INSERT INTO credit_transactions " +
                "(user_id, booking_id, amount, transaction_type, remarks) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int learnerId;
                BigDecimal credits;
                String statusStr;
                String skillTitle;

                try (PreparedStatement ps = conn.prepareStatement(lockBookingSql)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Booking not found.");
                        }
                        learnerId = rs.getInt("learner_id");
                        credits = rs.getBigDecimal("calculated_credits");
                        statusStr = rs.getString("status");
                        skillTitle = rs.getString("skill_title");
                    }
                }

                Booking.Status status = Booking.Status.valueOf(statusStr);
                if (status != Booking.Status.PENDING && status != Booking.Status.CONFIRMED) {
                    throw new IllegalStateException("Only PENDING or CONFIRMED bookings can be cancelled.");
                }

                BigDecimal escrowCredits;
                try (PreparedStatement lockPs = conn.prepareStatement(lockLearnerSql)) {
                    lockPs.setInt(1, learnerId);
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Learner account not found.");
                        }
                        escrowCredits = rs.getBigDecimal("escrow_credits");
                    }
                }

                if (escrowCredits.compareTo(credits) < 0) {
                    throw new IllegalStateException("Insufficient escrow balance to refund this booking.");
                }

                try (PreparedStatement updPs = conn.prepareStatement(refundLearnerSql)) {
                    updPs.setBigDecimal(1, credits);
                    updPs.setBigDecimal(2, credits);
                    updPs.setInt(3, learnerId);
                    updPs.executeUpdate();
                }

                try (PreparedStatement cancelPs = conn.prepareStatement(cancelBookingSql)) {
                    cancelPs.setInt(1, bookingId);
                    cancelPs.executeUpdate();
                }

                try (PreparedStatement txPs = conn.prepareStatement(insertTxSql)) {
                    txPs.setInt(1, learnerId);
                    txPs.setInt(2, bookingId);
                    txPs.setBigDecimal(3, credits);
                    txPs.setString(4, CreditTransaction.TransactionType.REFUND.name());
                    txPs.setString(5, "Escrow refunded for cancelled " + skillTitle + " session");
                    txPs.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private User.TutorTier determineTier(int completedCount) {
        if (completedCount >= 6) {
            return User.TutorTier.GOLD;
        }
        if (completedCount >= 3) {
            return User.TutorTier.SILVER;
        }
        return User.TutorTier.BRONZE;
    }

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setSkillId(rs.getInt("skill_id"));
        b.setLearnerId(rs.getInt("learner_id"));
        b.setTutorId(rs.getInt("tutor_id"));
        Timestamp sessionTs = rs.getTimestamp("session_datetime");
        if (sessionTs != null) {
            b.setSessionDatetime(sessionTs.toLocalDateTime());
        }
        b.setDurationHours(rs.getBigDecimal("duration_hours"));
        b.setCalculatedCredits(rs.getBigDecimal("calculated_credits"));
        b.setStatus(Booking.Status.valueOf(rs.getString("status")));
        b.setQrToken(rs.getString("qr_token"));
        b.setQrVerified(rs.getBoolean("is_qr_verified"));
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            b.setCreatedAt(createdTs.toLocalDateTime());
        }
        b.setSkillTitle(rs.getString("skill_title"));
        b.setLearnerName(rs.getString("learner_name"));
        b.setTutorName(rs.getString("tutor_name"));
        return b;
    }
}
