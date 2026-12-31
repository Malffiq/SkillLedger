package controller;

import model.Skill;
import model.User;

import java.math.BigDecimal;

/**
 * Strategy interface for calculating weighted Time-Credit costs for tutoring sessions.
 */
public interface CreditPricingStrategy {

    BigDecimal calculateSessionCredits(Skill skill, User.TutorTier tutorTier, BigDecimal durationHours);

    String explainCalculation(Skill skill, User.TutorTier tutorTier, BigDecimal durationHours);

    BigDecimal getDifficultyMultiplier(Skill.Difficulty difficulty);

    BigDecimal getTierMultiplier(User.TutorTier tutorTier);
}
