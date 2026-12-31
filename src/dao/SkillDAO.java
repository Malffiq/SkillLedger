package dao;

import model.Skill;
import model.User;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for tutoring skill listings with search, update, and soft-delete support.
 */
public class SkillDAO {

    private static final String BASE_SELECT =
            "SELECT s.skill_id, s.tutor_id, s.title, s.description, s.category, s.difficulty, " +
            "s.base_credit_rate, s.is_deleted, s.created_at, u.full_name AS tutor_name, u.tutor_tier " +
            "FROM skills s " +
            "INNER JOIN users u ON s.tutor_id = u.user_id ";

    public List<Skill> findActiveSkills() throws SQLException {
        return searchSkills(null, null, null, null, false);
    }

    public List<Skill> searchSkills(String keyword, String category, Skill.Difficulty difficulty,
                                    User.TutorTier tutorTier, boolean includeDeleted) throws SQLException {
        List<Skill> skills = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (!includeDeleted) {
            sql.append(" AND s.is_deleted = 0");
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(s.title) LIKE ? OR LOWER(COALESCE(s.description, '')) LIKE ? OR LOWER(u.full_name) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (category != null && !category.trim().isEmpty() && !"All Categories".equalsIgnoreCase(category.trim())) {
            sql.append(" AND s.category = ?");
            params.add(category.trim());
        }
        if (difficulty != null) {
            sql.append(" AND s.difficulty = ?");
            params.add(difficulty.name());
        }
        if (tutorTier != null) {
            sql.append(" AND u.tutor_tier = ?");
            params.add(tutorTier.name());
        }
        sql.append(" ORDER BY s.is_deleted ASC, s.skill_id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    skills.add(mapRow(rs));
                }
            }
        }
        return skills;
    }

    public Skill findById(int skillId) throws SQLException {
        String sql = BASE_SELECT + "WHERE s.skill_id = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, skillId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<String> findDistinctCategories() throws SQLException {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM skills WHERE is_deleted = 0 ORDER BY category";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                categories.add(rs.getString("category"));
            }
        }
        return categories;
    }

    public boolean addSkill(Skill skill) throws SQLException {
        String sql = "INSERT INTO skills (tutor_id, title, description, category, difficulty, base_credit_rate) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, skill.getTutorId());
            ps.setString(2, skill.getTitle().trim());
            ps.setString(3, skill.getDescription() == null ? null : skill.getDescription().trim());
            ps.setString(4, skill.getCategory().trim());
            ps.setString(5, skill.getDifficulty().name());
            ps.setBigDecimal(6, skill.getBaseCreditRate());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateSkill(Skill skill) throws SQLException {
        String sql = "UPDATE skills SET title = ?, description = ?, category = ?, difficulty = ?, base_credit_rate = ? " +
                "WHERE skill_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, skill.getTitle().trim());
            ps.setString(2, skill.getDescription() == null ? null : skill.getDescription().trim());
            ps.setString(3, skill.getCategory().trim());
            ps.setString(4, skill.getDifficulty().name());
            ps.setBigDecimal(5, skill.getBaseCreditRate());
            ps.setInt(6, skill.getSkillId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean softDeleteSkill(int skillId) throws SQLException {
        String sql = "UPDATE skills SET is_deleted = 1 WHERE skill_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, skillId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean restoreSkill(int skillId) throws SQLException {
        String sql = "UPDATE skills SET is_deleted = 0 WHERE skill_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, skillId);
            return ps.executeUpdate() > 0;
        }
    }

    private Skill mapRow(ResultSet rs) throws SQLException {
        Skill s = new Skill();
        s.setSkillId(rs.getInt("skill_id"));
        s.setTutorId(rs.getInt("tutor_id"));
        s.setTitle(rs.getString("title"));
        s.setDescription(rs.getString("description"));
        s.setCategory(rs.getString("category"));
        s.setDifficulty(Skill.Difficulty.valueOf(rs.getString("difficulty")));
        s.setBaseCreditRate(rs.getBigDecimal("base_credit_rate"));
        s.setDeleted(rs.getBoolean("is_deleted"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            s.setCreatedAt(ts.toLocalDateTime());
        }
        s.setTutorName(rs.getString("tutor_name"));
        s.setTutorTier(User.TutorTier.valueOf(rs.getString("tutor_tier")));
        return s;
    }
}
