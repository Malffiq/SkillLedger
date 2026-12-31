package model;

/**
 * Represents a recommended peer tutoring match or reciprocal two-way skill swap.
 */
public class SwapMatch {

    private final Skill targetSkill;
    private final Skill userOfferedSkill;
    private final String matchType;
    private final int matchScore;
    private final String reason;

    public SwapMatch(Skill targetSkill, Skill userOfferedSkill, String matchType, int matchScore, String reason) {
        this.targetSkill = targetSkill;
        this.userOfferedSkill = userOfferedSkill;
        this.matchType = matchType;
        this.matchScore = matchScore;
        this.reason = reason;
    }

    public Skill getTargetSkill() {
        return targetSkill;
    }

    public Skill getUserOfferedSkill() {
        return userOfferedSkill;
    }

    public String getMatchType() {
        return matchType;
    }

    public int getMatchScore() {
        return matchScore;
    }

    public String getReason() {
        return reason;
    }
}
