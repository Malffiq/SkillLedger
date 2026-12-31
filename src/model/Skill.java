package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Skill {

    public enum Difficulty {
        BEGINNER,
        INTERMEDIATE,
        ADVANCED
    }

    private int skillId;
    private int tutorId;
    private String title;
    private String description;
    private String category;
    private Difficulty difficulty;
    private BigDecimal baseCreditRate;
    private boolean deleted;
    private LocalDateTime createdAt;
    private String tutorName;
    private User.TutorTier tutorTier;

    public Skill() {
    }

    public Skill(int tutorId, String title, String description, String category, Difficulty difficulty, BigDecimal baseCreditRate) {
        this.tutorId = tutorId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.difficulty = (difficulty != null) ? difficulty : Difficulty.BEGINNER;
        this.baseCreditRate = (baseCreditRate != null) ? baseCreditRate : new BigDecimal("1.00");
        this.deleted = false;
    }

    public int getSkillId() {
        return skillId;
    }

    public void setSkillId(int skillId) {
        this.skillId = skillId;
    }

    public int getTutorId() {
        return tutorId;
    }

    public void setTutorId(int tutorId) {
        this.tutorId = tutorId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public BigDecimal getBaseCreditRate() {
        return baseCreditRate;
    }

    public void setBaseCreditRate(BigDecimal baseCreditRate) {
        this.baseCreditRate = baseCreditRate;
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

    public String getTutorName() {
        return tutorName;
    }

    public void setTutorName(String tutorName) {
        this.tutorName = tutorName;
    }

    public User.TutorTier getTutorTier() {
        return tutorTier;
    }

    public void setTutorTier(User.TutorTier tutorTier) {
        this.tutorTier = tutorTier;
    }

    @Override
    public String toString() {
        return "Skill{" +
                "skillId=" + skillId +
                ", tutorId=" + tutorId +
                ", title='" + title + '\'' +
                ", category='" + category + '\'' +
                ", difficulty=" + difficulty +
                ", baseCreditRate=" + baseCreditRate +
                ", deleted=" + deleted +
                '}';
    }
}