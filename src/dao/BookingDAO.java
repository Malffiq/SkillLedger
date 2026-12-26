package dao;

import model.Booking;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for tutoring session bookings with joined skill and participant names.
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
