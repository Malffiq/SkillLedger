package controller;

import dao.UserDAO;
import model.Student;
import model.User;
import util.PasswordUtil;

import java.sql.SQLException;

/**
 * Handles user authentication and new student registration.
 */
public class AuthController {

    private final UserDAO userDAO;

    public AuthController() {
        this.userDAO = new UserDAO();
    }

    public User login(String identifier, String rawPassword) throws SQLException {
        String trimmedId = (identifier == null) ? "" : identifier.trim();
        if (trimmedId.isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Email/Matric No and password are required.");
        }

        User user = userDAO.findByEmailOrMatric(trimmedId);
        if (user == null || !PasswordUtil.verifyPassword(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email/matric number or password.");
        }
        return user;
    }

    public Student registerStudent(String fullName, String matricNo, String email, String rawPassword)
            throws SQLException {
        String name = (fullName == null) ? "" : fullName.trim();
        String matric = (matricNo == null) ? "" : matricNo.trim().toUpperCase();
        String mail = (email == null) ? "" : email.trim().toLowerCase();

        if (name.isEmpty() || matric.isEmpty() || mail.isEmpty() || rawPassword == null) {
            throw new IllegalArgumentException("All registration fields are required.");
        }
        if (!mail.contains("@")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (rawPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }
        if (userDAO.existsByEmailOrMatric(mail, matric)) {
            throw new IllegalArgumentException("An account with that email or matric number already exists.");
        }

        String passwordHash = PasswordUtil.hashPassword(rawPassword);
        Student student = new Student(name, matric, mail, passwordHash);
        return (Student) userDAO.createStudentWithStarterBonus(student);
    }
}
