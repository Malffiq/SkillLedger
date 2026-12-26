package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class User {

    public enum Role {
        STUDENT,
        ADMIN
    }

    public enum TutorTier {
        BRONZE,
        SILVER,
        GOLD
    }

    private int userId;
    private String fullName;
    private String matricNo;
    private String email;
    private String passwordHash;
    private Role role;
    private BigDecimal availableCredits;
    private BigDecimal escrowCredits;
    private BigDecimal reputationScore;
    private TutorTier tutorTier;
    private boolean deleted;
    private LocalDateTime createdAt;

    public User() {
    }

    public User(String fullName, String matricNo, String email, String passwordHash, Role role) {
        this.fullName = fullName;
        this.matricNo = matricNo;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = (role != null) ? role : Role.STUDENT;
        this.availableCredits = new BigDecimal("10.00");
        this.escrowCredits = new BigDecimal("0.00");
        this.reputationScore = new BigDecimal("5.00");
        this.tutorTier = TutorTier.BRONZE;
        this.deleted = false;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getMatricNo() {
        return matricNo;
    }

    public void setMatricNo(String matricNo) {
        this.matricNo = matricNo;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public BigDecimal getAvailableCredits() {
        return availableCredits;
    }

    public void setAvailableCredits(BigDecimal availableCredits) {
        this.availableCredits = availableCredits;
    }

    public BigDecimal getEscrowCredits() {
        return escrowCredits;
    }

    public void setEscrowCredits(BigDecimal escrowCredits) {
        this.escrowCredits = escrowCredits;
    }

    public BigDecimal getReputationScore() {
        return reputationScore;
    }

    public void setReputationScore(BigDecimal reputationScore) {
        this.reputationScore = reputationScore;
    }

    public TutorTier getTutorTier() {
        return tutorTier;
    }

    public void setTutorTier(TutorTier tutorTier) {
        this.tutorTier = tutorTier;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getDashboardTitle() {
        return "SkillLedger";
    }

    public boolean canManageAllUsers() {
        return false;
    }

    @Override
    public String toString() {
        return "User{" +
                "userId=" + userId +
                ", fullName='" + fullName + '\'' +
                ", matricNo='" + matricNo + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", availableCredits=" + availableCredits +
                ", escrowCredits=" + escrowCredits +
                ", reputationScore=" + reputationScore +
                ", tutorTier=" + tutorTier +
                ", deleted=" + deleted +
                '}';
    }
}