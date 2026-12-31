package dao;

import model.CreditTransaction;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for immutable Time-Credit ledger transactions.
 */
public class TransactionDAO {

    public List<CreditTransaction> findAllTransactions() throws SQLException {
        List<CreditTransaction> transactions = new ArrayList<>();
        String sql = "SELECT transaction_id, user_id, booking_id, amount, transaction_type, remarks, created_at " +
                "FROM credit_transactions ORDER BY transaction_id DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                transactions.add(mapRow(rs));
            }
        }
        return transactions;
    }

    public List<CreditTransaction> findByUserId(int userId) throws SQLException {
        List<CreditTransaction> transactions = new ArrayList<>();
        String sql = "SELECT transaction_id, user_id, booking_id, amount, transaction_type, remarks, created_at " +
                "FROM credit_transactions WHERE user_id = ? ORDER BY transaction_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapRow(rs));
                }
            }
        }
        return transactions;
    }

    private CreditTransaction mapRow(ResultSet rs) throws SQLException {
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
        return tx;
    }
}
