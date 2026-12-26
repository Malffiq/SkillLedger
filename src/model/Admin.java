package model;

/**
 * Represents an administrator with full visibility over users, bookings, and credit ledgers.
 */
public class Admin extends User {

    public Admin() {
        super();
        setRole(Role.ADMIN);
    }

    public Admin(String fullName, String matricNo, String email, String passwordHash) {
        super(fullName, matricNo, email, passwordHash, Role.ADMIN);
    }

    @Override
    public String getDashboardTitle() {
        return "SkillLedger — Admin Dashboard";
    }

    @Override
    public boolean canManageAllUsers() {
        return true;
    }
}
