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
 * Data Access Object for tutoring session bookings.
 */
public class BookingDAO {

    public List<Booking> findAllBookings() throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT booking_id, skill_id, learner_id, tutor_id, session_datetime, " +
                "duration_hours, calculated_credits, status, qr_token, is_qr_verified, created_at " +
                "FROM bookings ORDER BY booking_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                bookings.add(mapRow(rs));
            }
        }
        return bookings;
    }

    public List<Booking> findBookingsByUser(int userId) throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT booking_id, skill_id, learner_id, tutor_id, session_datetime, " +
                "duration_hours, calculated_credits, status, qr_token, is_qr_verified, created_at " +
                "FROM bookings WHERE learner_id = ? OR tutor_id = ? ORDER BY booking_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, userId);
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
        return b;
    }
}
