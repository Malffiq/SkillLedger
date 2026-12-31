package controller;

import model.Skill;
import model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Default weighted Time-Credit pricing strategy combining skill difficulty
 * and tutor reputation tier multipliers.
 */
public class WeightedCreditCalculator implements CreditPricingStrategy {

    private static final BigDecimal MAX_DURATION_HOURS = new BigDecimal("8.00");

    @Override
    public BigDecimal calculateSessionCredits(Skill skill, User.TutorTier tutorTier, BigDecimal durationHours) {
        validateInputs(skill, tutorTier, durationHours);
        BigDecimal difficultyMultiplier = getDifficultyMultiplier(skill.getDifficulty());
        BigDecimal tierMultiplier = getTierMultiplier(tutorTier);

        return skill.getBaseCreditRate()
                .multiply(durationHours)
                .multiply(difficultyMultiplier)
                .multiply(tierMultiplier)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String explainCalculation(Skill skill, User.TutorTier tutorTier, BigDecimal durationHours) {
        validateInputs(skill, tutorTier, durationHours);
        BigDecimal difficultyMultiplier = getDifficultyMultiplier(skill.getDifficulty());
        BigDecimal tierMultiplier = getTierMultiplier(tutorTier);
        BigDecimal total = calculateSessionCredits(skill, tutorTier, durationHours);

        return String.format(
                "%s/hr x %s hr x %s (%s) x %s (%s) = %s credits",
                skill.getBaseCreditRate().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                durationHours.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                difficultyMultiplier.toPlainString(),
                skill.getDifficulty().name(),
                tierMultiplier.toPlainString(),
                tutorTier.name(),
                total.toPlainString()
        );
    }

    @Override
    public BigDecimal getDifficultyMultiplier(Skill.Difficulty difficulty) {
        if (difficulty == null) {
            throw new IllegalArgumentException("Skill difficulty is required.");
        }
        switch (difficulty) {
            case BEGINNER:
                return new BigDecimal("1.00");
            case INTERMEDIATE:
                return new BigDecimal("1.20");
            case ADVANCED:
                return new BigDecimal("1.50");
            default:
                throw new IllegalArgumentException("Unsupported difficulty: " + difficulty);
        }
    }

    @Override
    public BigDecimal getTierMultiplier(User.TutorTier tutorTier) {
        if (tutorTier == null) {
            throw new IllegalArgumentException("Tutor tier is required.");
        }
        switch (tutorTier) {
            case BRONZE:
                return new BigDecimal("1.00");
            case SILVER:
                return new BigDecimal("1.10");
            case GOLD:
                return new BigDecimal("1.25");
            default:
                throw new IllegalArgumentException("Unsupported tutor tier: " + tutorTier);
        }
    }

    private void validateInputs(Skill skill, User.TutorTier tutorTier, BigDecimal durationHours) {
        if (skill == null) {
            throw new IllegalArgumentException("Skill is required for credit calculation.");
        }
        if (skill.getDifficulty() == null) {
            throw new IllegalArgumentException("Skill difficulty is required.");
        }
        if (skill.getBaseCreditRate() == null || skill.getBaseCreditRate().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Base credit rate must be greater than zero.");
        }
        if (tutorTier == null) {
            throw new IllegalArgumentException("Tutor tier is required.");
        }
        if (durationHours == null
                || durationHours.compareTo(BigDecimal.ZERO) <= 0
                || durationHours.compareTo(MAX_DURATION_HOURS) > 0) {
            throw new IllegalArgumentException("Duration must be between 0.01 and 8.00 hours.");
        }
    }
}
