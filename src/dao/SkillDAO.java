package dao;

import model.Skill;
import util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for tutoring skill listings.
 */
public class SkillDAO {

    public List<Skill> findActiveSkills() throws SQLException {
        List<Skill> skills = new ArrayList<>();
        String sql = "SELECT skill_id, tutor_id, title, description, category, difficulty, " +
                "base_credit_rate, is_deleted, created_at " +
                "FROM skills WHERE is_deleted = 0 ORDER BY skill_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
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
                skills.add(s);
            }
        }
        return skills;
    }

    public boolean addSkill(Skill skill) throws SQLException {
        String sql = "INSERT INTO skills (tutor_id, title, description, category, difficulty, base_credit_rate) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, skill.getTutorId());
            ps.setString(2, skill.getTitle());
            ps.setString(3, skill.getDescription());
            ps.setString(4, skill.getCategory());
            ps.setString(5, skill.getDifficulty().name());
            ps.setBigDecimal(6, skill.getBaseCreditRate());
            return ps.executeUpdate() > 0;
        }
    }
}
