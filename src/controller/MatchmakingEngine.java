package controller;

import model.Booking;
import model.Skill;
import model.SwapMatch;
import model.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Smart recommendation engine that highlights direct reciprocal two-way skill swaps,
 * complementary category swaps, and affordable high-tier peer tutors.
 */
public class MatchmakingEngine {

    public List<SwapMatch> findMatches(User currentUser, List<Skill> allActiveSkills, List<Booking> userBookings) {
        List<SwapMatch> matches = new ArrayList<>();
        if (currentUser == null || allActiveSkills == null || allActiveSkills.isEmpty()) {
            return matches;
        }

        int currentUserId = currentUser.getUserId();
        BigDecimal availableCredits = currentUser.getAvailableCredits() != null
                ? currentUser.getAvailableCredits()
                : BigDecimal.ZERO;

        List<Skill> userSkills = new ArrayList<>();
        Map<Integer, Skill> userSkillById = new HashMap<>();
        Set<String> userCategories = new HashSet<>();

        for (Skill skill : allActiveSkills) {
            if (!skill.isDeleted() && skill.getTutorId() == currentUserId) {
                userSkills.add(skill);
                userSkillById.put(skill.getSkillId(), skill);
                if (skill.getCategory() != null) {
                    userCategories.add(skill.getCategory().trim().toLowerCase());
                }
            }
        }

        // Map partner user ID -> skill that partner booked from currentUser
        Map<Integer, Skill> partnerBookedSkill = new HashMap<>();
        if (userBookings != null) {
            for (Booking b : userBookings) {
                if (b.getTutorId() == currentUserId && b.getLearnerId() != currentUserId
                        && b.getStatus() != Booking.Status.CANCELLED) {
                    Skill booked = userSkillById.get(b.getSkillId());
                    partnerBookedSkill.putIfAbsent(b.getLearnerId(), booked);
                }
            }
        }

        for (Skill candidate : allActiveSkills) {
            if (candidate.isDeleted() || candidate.getTutorId() == currentUserId) {
                continue;
            }

            boolean affordable = candidate.getBaseCreditRate() != null
                    && candidate.getBaseCreditRate().compareTo(availableCredits) <= 0;
            User.TutorTier tier = candidate.getTutorTier() != null ? candidate.getTutorTier() : User.TutorTier.BRONZE;
            String tutorDisplay = candidate.getTutorName() != null
                    ? candidate.getTutorName()
                    : ("User #" + candidate.getTutorId());
            String candidateCat = candidate.getCategory() == null ? "" : candidate.getCategory().trim().toLowerCase();

            if (partnerBookedSkill.containsKey(candidate.getTutorId()) && !userSkills.isEmpty()) {
                Skill swapSkill = partnerBookedSkill.get(candidate.getTutorId());
                if (swapSkill == null) {
                    swapSkill = userSkills.get(0);
                }
                int score = 95;
                if (affordable) {
                    score += 3;
                }
                if (tier == User.TutorTier.GOLD) {
                    score += 2;
                } else if (tier == User.TutorTier.SILVER) {
                    score += 1;
                }
                String reason = String.format(
                        "Mutual swap: %s already booked your skill and teaches %s!",
                        tutorDisplay,
                        candidate.getTitle()
                );
                matches.add(new SwapMatch(candidate, swapSkill, "Direct Mutual Swap", Math.min(score, 100), reason));
            } else if (!userSkills.isEmpty() && !userCategories.contains(candidateCat)) {
                int score = 75;
                if (affordable) {
                    score += 5;
                }
                if (tier == User.TutorTier.GOLD) {
                    score += 10;
                } else if (tier == User.TutorTier.SILVER) {
                    score += 5;
                }
                Skill offered = userSkills.get(0);
                String reason = String.format(
                        "Complementary swap: Offer \"%s\" in exchange for learning %s.",
                        offered.getTitle(),
                        candidate.getCategory()
                );
                matches.add(new SwapMatch(candidate, offered, "Complementary Swap", Math.min(score, 90), reason));
            } else {
                int score = 60;
                if (affordable) {
                    score += 8;
                }
                if (tier == User.TutorTier.GOLD) {
                    score += 7;
                } else if (tier == User.TutorTier.SILVER) {
                    score += 4;
                }
                String reason = String.format(
                        "%s tutor (%s/hr)%s",
                        tier.name(),
                        candidate.getBaseCreditRate() != null ? candidate.getBaseCreditRate().toPlainString() : "N/A",
                        affordable ? " — fits your available credits" : " — earn more credits to book"
                );
                matches.add(new SwapMatch(candidate, null, "Recommended Tutor", Math.min(score, 75), reason));
            }
        }

        matches.sort(Comparator
                .comparingInt(SwapMatch::getMatchScore).reversed()
                .thenComparing(m -> m.getTargetSkill().getBaseCreditRate() != null
                        ? m.getTargetSkill().getBaseCreditRate()
                        : BigDecimal.ZERO));

        return matches;
    }
}
