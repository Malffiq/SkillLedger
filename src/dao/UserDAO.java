package dao;

import model.Admin;
import model.CreditTransaction;
import model.Student;
import model.User;
import util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for user accounts and student registration with starter credits.
 */
public class UserDAO {

    private static final BigDecimal STARTER_BONUS = new BigDecimal("10.00");

    public List<User> findActiveUsers() throws SQLException {
        return searchUsers(null, false);
    }

    public List<User> searchUsers(String keyword, boolean includeDeleted) throws SQLException {
        List<User> users = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT user_id, full_name, matric_no, email, role, available_credits, " +
                "escrow_credits, reputation_score, tutor_tier, is_deleted, created_at " +
                "FROM users WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (!includeDeleted) {
            sql.append(" AND is_deleted = 0");
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(full_name) LIKE ? OR LOWER(matric_no) LIKE ? OR LOWER(email) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY is_deleted ASC, user_id ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRow(rs, false));
                }
            }
        }
        return users;
    }

    public boolean softDeleteUser(int userId) throws SQLException {
        String sql = "UPDATE users SET is_deleted = 1 WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean restoreUser(int userId) throws SQLException {
        String sql = "UPDATE users SET is_deleted = 0 WHERE user_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public User findById(int userId) throws SQLException {
        String sql = "SELECT user_id, full_name, matric_no, email, role, available_credits, " +
                "escrow_credits, reputation_score, tutor_tier, is_deleted, created_at " +
                "FROM users WHERE user_id = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs, false);
                }
            }
        }
        return null;
    }

    public User findByEmailOrMatric(String identifier) throws SQLException {
        String sql = "SELECT user_id, full_name, matric_no, email, password_hash, role, available_credits, " +
                "escrow_credits, reputation_score, tutor_tier, is_deleted, created_at " +
                "FROM users WHERE is_deleted = 0 AND (email = ? OR matric_no = ?) LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, identifier);
            ps.setString(2, identifier);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs, true);
                }
            }
        }
        return null;
    }

    public boolean existsByEmailOrMatric(String email, String matricNo) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ? OR matric_no = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, matricNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public User createStudentWithStarterBonus(Student student) throws SQLException {
        String insertUserSql = "INSERT INTO users (full_name, matric_no, email, password_hash, role, " +
                "available_credits, escrow_credits, reputation_score, tutor_tier, is_deleted) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)";
        String insertTxSql = "INSERT INTO credit_transactions (user_id, booking_id, amount, transaction_type, remarks) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int generatedUserId;
                try (PreparedStatement ps = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, student.getFullName());
                    ps.setString(2, student.getMatricNo());
                    ps.setString(3, student.getEmail());
                    ps.setString(4, student.getPasswordHash());
                    ps.setString(5, User.Role.STUDENT.name());
                    ps.setBigDecimal(6, STARTER_BONUS);
                    ps.setBigDecimal(7, BigDecimal.ZERO.setScale(2));
                    ps.setBigDecimal(8, new BigDecimal("5.00"));
                    ps.setString(9, User.TutorTier.BRONZE.name());
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Creating student failed: no generated user ID.");
                        }
                        generatedUserId = keys.getInt(1);
                    }
                }

                try (PreparedStatement txPs = conn.prepareStatement(insertTxSql)) {
                    txPs.setInt(1, generatedUserId);
                    txPs.setNull(2, Types.INTEGER);
                    txPs.setBigDecimal(3, STARTER_BONUS);
                    txPs.setString(4, CreditTransaction.TransactionType.STARTER_BONUS.name());
                    txPs.setString(5, "Initial student Time-Credit grant");
                    txPs.executeUpdate();
                }

                conn.commit();
                student.setUserId(generatedUserId);
                student.setAvailableCredits(STARTER_BONUS);
                student.setEscrowCredits(BigDecimal.ZERO.setScale(2));
                student.setReputationScore(new BigDecimal("5.00"));
                student.setTutorTier(User.TutorTier.BRONZE);
                student.setDeleted(false);
                return student;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private User mapRow(ResultSet rs, boolean includePasswordHash) throws SQLException {
        User.Role role = User.Role.valueOf(rs.getString("role"));
        User user = (role == User.Role.ADMIN) ? new Admin() : new Student();
        user.setUserId(rs.getInt("user_id"));
        user.setFullName(rs.getString("full_name"));
        user.setMatricNo(rs.getString("matric_no"));
        user.setEmail(rs.getString("email"));
        if (includePasswordHash) {
            user.setPasswordHash(rs.getString("password_hash"));
        }
        user.setRole(role);
        user.setAvailableCredits(rs.getBigDecimal("available_credits"));
        user.setEscrowCredits(rs.getBigDecimal("escrow_credits"));
        user.setReputationScore(rs.getBigDecimal("reputation_score"));
        user.setTutorTier(User.TutorTier.valueOf(rs.getString("tutor_tier")));
        user.setDeleted(rs.getBoolean("is_deleted"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            user.setCreatedAt(ts.toLocalDateTime());
        }
        return user;
    }
}
