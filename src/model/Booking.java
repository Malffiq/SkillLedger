package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Booking {

    public enum Status {
        PENDING,
        CONFIRMED,
        COMPLETED,
        CANCELLED
    }

    private int bookingId;
    private int skillId;
    private int learnerId;
    private int tutorId;
    private LocalDateTime sessionDatetime;
    private BigDecimal durationHours;
    private BigDecimal calculatedCredits;
    private Status status;
    private String qrToken;
    private boolean qrVerified;
    private LocalDateTime createdAt;
    private String skillTitle;
    private String learnerName;
    private String tutorName;

    public Booking() {
    }

    public Booking(int skillId, int learnerId, int tutorId, LocalDateTime sessionDatetime,
                   BigDecimal durationHours, BigDecimal calculatedCredits) {
        this.skillId = skillId;
        this.learnerId = learnerId;
        this.tutorId = tutorId;
        this.sessionDatetime = sessionDatetime;
        this.durationHours = durationHours;
        this.calculatedCredits = calculatedCredits;
        this.status = Status.PENDING;
        this.qrVerified = false;
    }

    public int getBookingId() {
        return bookingId;
    }

    public void setBookingId(int bookingId) {
        this.bookingId = bookingId;
    }

    public int getSkillId() {
        return skillId;
    }

    public void setSkillId(int skillId) {
        this.skillId = skillId;
    }

    public int getLearnerId() {
        return learnerId;
    }

    public void setLearnerId(int learnerId) {
        this.learnerId = learnerId;
    }

    public int getTutorId() {
        return tutorId;
    }

    public void setTutorId(int tutorId) {
        this.tutorId = tutorId;
    }

    public LocalDateTime getSessionDatetime() {
        return sessionDatetime;
    }

    public void setSessionDatetime(LocalDateTime sessionDatetime) {
        this.sessionDatetime = sessionDatetime;
    }

    public BigDecimal getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(BigDecimal durationHours) {
        this.durationHours = durationHours;
    }

    public BigDecimal getCalculatedCredits() {
        return calculatedCredits;
    }

    public void setCalculatedCredits(BigDecimal calculatedCredits) {
        this.calculatedCredits = calculatedCredits;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getQrToken() {
        return qrToken;
    }

    public void setQrToken(String qrToken) {
        this.qrToken = qrToken;
    }

    public boolean isQrVerified() {
        return qrVerified;
    }

    public void setQrVerified(boolean qrVerified) {
        this.qrVerified = qrVerified;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getSkillTitle() {
        return skillTitle;
    }

    public void setSkillTitle(String skillTitle) {
        this.skillTitle = skillTitle;
    }

    public String getLearnerName() {
        return learnerName;
    }

    public void setLearnerName(String learnerName) {
        this.learnerName = learnerName;
    }

    public String getTutorName() {
        return tutorName;
    }

    public void setTutorName(String tutorName) {
        this.tutorName = tutorName;
    }

    @Override
    public String toString() {
        return "Booking{" +
                "bookingId=" + bookingId +
                ", skillId=" + skillId +
                ", learnerId=" + learnerId +
                ", tutorId=" + tutorId +
                ", sessionDatetime=" + sessionDatetime +
                ", durationHours=" + durationHours +
                ", calculatedCredits=" + calculatedCredits +
                ", status=" + status +
                ", qrVerified=" + qrVerified +
                '}';
    }
}