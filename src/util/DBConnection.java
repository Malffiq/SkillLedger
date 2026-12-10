package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/skillledger_db";
    private static final String USER = "root";
    private static final String PASSWORD = "root";

    // Private constructor prevents accidental instantiation of this utility class
    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // Quick temporary check—remove or comment this out once tested
/*   public static void main(String[] args) {
        try (Connection conn = getConnection()) {
            System.out.println("Connected to skillLedger_db successfully!");
        } catch (SQLException e) {
            System.out.println("Connection failed: " + e.getMessage());
        }
    } */
}