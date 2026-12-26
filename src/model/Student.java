package model;

/**
 * Represents a student user who can both learn and tutor skills on SkillLedger.
 */
public class Student extends User {

    public Student() {
        super();
        setRole(Role.STUDENT);
    }

    public Student(String fullName, String matricNo, String email, String passwordHash) {
        super(fullName, matricNo, email, passwordHash, Role.STUDENT);
    }

    @Override
    public String getDashboardTitle() {
        return "SkillLedger — Student Dashboard";
    }
}
