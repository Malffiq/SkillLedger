package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CreditTransaction {

    public enum TransactionType {
        STARTER_BONUS,
        ESCROW_HOLD,
        EARN,
        SPEND,
        REFUND,
        ADMIN_ADJUST
    }

    private int transactionId;
    private int userId;
    private Integer bookingId; // Nullable for STARTER_BONUS and ADMIN_ADJUST
    private BigDecimal amount;
    private TransactionType transactionType;
    private String remarks;
    private LocalDateTime createdAt;

    public CreditTransaction() {
    }

    public CreditTransaction(int userId, Integer bookingId, BigDecimal amount,
                             TransactionType transactionType, String remarks) {
        this.userId = userId;
        this.bookingId = bookingId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.remarks = remarks;
    }

    public int getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(int transactionId) {
        this.transactionId = transactionId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Integer getBookingId() {
        return bookingId;
    }

    public void setBookingId(Integer bookingId) {
        this.bookingId = bookingId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "CreditTransaction{" +
                "transactionId=" + transactionId +
                ", userId=" + userId +
                ", bookingId=" + bookingId +
                ", amount=" + amount +
                ", transactionType=" + transactionType +
                ", remarks='" + remarks + '\'' +
                '}';
    }
}