package controller;

import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.User;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class SkillLedgerController {

    public List<User> getActiveUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT user_id, full_name, matric_no, email, role, available_credits, " +
                "escrow_credits, reputation_score, tutor_tier, is_deleted, created_at " +
                "FROM users WHERE is_deleted = 0 ORDER BY user_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                User u = new User();
                u.setUserId(rs.getInt("user_id"));
                u.setFullName(rs.getString("full_name"));
                u.setMatricNo(rs.getString("matric_no"));
                u.setEmail(rs.getString("email"));
                u.setRole(User.Role.valueOf(rs.getString("role")));
                u.setAvailableCredits(rs.getBigDecimal("available_credits"));
                u.setEscrowCredits(rs.getBigDecimal("escrow_credits"));
                u.setReputationScore(rs.getBigDecimal("reputation_score"));
                u.setTutorTier(User.TutorTier.valueOf(rs.getString("tutor_tier")));
                u.setDeleted(rs.getBoolean("is_deleted"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) {
                    u.setCreatedAt(ts.toLocalDateTime());
                }
                users.add(u);
            }
        }
        return users;
    }

    public List<Skill> getActiveSkills() throws SQLException {
        List<Skill> skills = new ArrayList<>();
        String sql = "SELECT skill_id, tutor_id, title, description, category, difficulty, " +
                "base_credit_rate, is_deleted, created_at " +
                "FROM skills WHERE is_deleted = 0 ORDER BY skill_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Skill s = new Skill();
                s.setSkillId(rs.getInt("skill_id"));
                s.setTutorId(rs.getInt("tutor_id"));
                s.setTitle(rs.getString("title"));
                s.setDescription(rs.getString("description"));
                s.setCategory(rs.getString("category"));
                s.setDifficulty(Skill.Difficulty.valueOf(rs.getString("difficulty")));
                s.setBaseCreditRate(rs.getBigDecimal("base_credit_rate"));
                s.setDeleted(rs.getBoolean("is_deleted"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) {
                    s.setCreatedAt(ts.toLocalDateTime());
                }
                skills.add(s);
            }
        }
        return skills;
    }

    public List<Booking> getAllBookings() throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT booking_id, skill_id, learner_id, tutor_id, session_datetime, " +
                "duration_hours, calculated_credits, status, qr_token, is_qr_verified, created_at " +
                "FROM bookings ORDER BY booking_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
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
                bookings.add(b);
            }
        }
        return bookings;
    }

    public List<CreditTransaction> getTransactionsByUser(int userId) throws SQLException {
        List<CreditTransaction> transactions = new ArrayList<>();
        String sql = "SELECT transaction_id, user_id, booking_id, amount, transaction_type, remarks, created_at " +
                "FROM credit_transactions WHERE user_id = ? ORDER BY transaction_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CreditTransaction tx = new CreditTransaction();
                    tx.setTransactionId(rs.getInt("transaction_id"));
                    tx.setUserId(rs.getInt("user_id"));
                    int bookingId = rs.getInt("booking_id");
                    tx.setBookingId(rs.wasNull() ? null : bookingId);
                    tx.setAmount(rs.getBigDecimal("amount"));
                    tx.setTransactionType(CreditTransaction.TransactionType.valueOf(rs.getString("transaction_type")));
                    tx.setRemarks(rs.getString("remarks"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        tx.setCreatedAt(ts.toLocalDateTime());
                    }
                    transactions.add(tx);
                }
            }
        }
        return transactions;
    }

    public boolean addSkill(Skill skill) throws SQLException {
        String sql = "INSERT INTO skills (tutor_id, title, description, category, difficulty, base_credit_rate) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, skill.getTutorId());
            ps.setString(2, skill.getTitle());
            ps.setString(3, skill.getDescription());
            ps.setString(4, skill.getCategory());
            ps.setString(5, skill.getDifficulty().name());
            ps.setBigDecimal(6, skill.getBaseCreditRate());
            return ps.executeUpdate() > 0;
        }
    }
}