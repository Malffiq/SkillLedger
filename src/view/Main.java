package view;

import controller.SkillLedgerController;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        SkillLedgerController controller = new SkillLedgerController();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n==========================================");
            System.out.println("      SkillLedger - Pre Demo 1 Menu       ");
            System.out.println("==========================================");
            System.out.println("1. View Active Users");
            System.out.println("2. View Active Skills (is_deleted = 0)");
            System.out.println("3. View All Bookings");
            System.out.println("4. View User Credit Ledger");
            System.out.println("5. Add New Skill Listing");
            System.out.println("0. Exit");
            System.out.print("Select an option: ");

            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        List<User> users = controller.getActiveUsers();
                        System.out.println("\n--- Active Users (" + users.size() + ") ---");
                        for (User u : users) {
                            System.out.printf("[%d] %s (%s) | Role: %s | Available: %s | Escrow: %s | Tier: %s%n",
                                    u.getUserId(), u.getFullName(), u.getMatricNo(), u.getRole(),
                                    u.getAvailableCredits(), u.getEscrowCredits(), u.getTutorTier());
                        }
                        break;

                    case "2":
                        List<Skill> skills = controller.getActiveSkills();
                        System.out.println("\n--- Active Skills (" + skills.size() + ") ---");
                        for (Skill s : skills) {
                            System.out.printf("[%d] %s | Category: %s | Level: %s | Rate: %s credits/hr (Tutor ID: %d)%n",
                                    s.getSkillId(), s.getTitle(), s.getCategory(),
                                    s.getDifficulty(), s.getBaseCreditRate(), s.getTutorId());
                        }
                        break;

                    case "3":
                        List<Booking> bookings = controller.getAllBookings();
                        System.out.println("\n--- Bookings (" + bookings.size() + ") ---");
                        for (Booking b : bookings) {
                            System.out.printf("[%d] Skill #%d | Learner #%d -> Tutor #%d | %s | %s hrs (%s credits) | Status: %s | QR Verified: %s%n",
                                    b.getBookingId(), b.getSkillId(), b.getLearnerId(), b.getTutorId(),
                                    b.getSessionDatetime(), b.getDurationHours(), b.getCalculatedCredits(),
                                    b.getStatus(), b.isQrVerified());
                        }
                        break;

                    case "4":
                        System.out.print("Enter User ID (e.g., 1 for Affiq, 2 for Eugene): ");
                        int userId = Integer.parseInt(scanner.nextLine().trim());
                        List<CreditTransaction> txs = controller.getTransactionsByUser(userId);
                        System.out.println("\n--- Credit Ledger for User #" + userId + " (" + txs.size() + " entries) ---");
                        for (CreditTransaction tx : txs) {
                            System.out.printf("[%d] Type: %-13s | Amount: %6s | Booking ID: %-4s | %s%n",
                                    tx.getTransactionId(), tx.getTransactionType(), tx.getAmount(),
                                    (tx.getBookingId() == null ? "N/A" : tx.getBookingId()), tx.getRemarks());
                        }
                        break;

                    case "5":
                        System.out.print("Tutor User ID (e.g., 1 or 2): ");
                        int tutorId = Integer.parseInt(scanner.nextLine().trim());
                        System.out.print("Skill Title: ");
                        String title = scanner.nextLine().trim();
                        System.out.print("Description: ");
                        String desc = scanner.nextLine().trim();
                        System.out.print("Category: ");
                        String category = scanner.nextLine().trim();
                        System.out.print("Difficulty (BEGINNER / INTERMEDIATE / ADVANCED): ");
                        Skill.Difficulty diff = Skill.Difficulty.valueOf(scanner.nextLine().trim().toUpperCase());
                        System.out.print("Base Credit Rate (e.g., 2.00): ");
                        BigDecimal rate = new BigDecimal(scanner.nextLine().trim());

                        Skill newSkill = new Skill(tutorId, title, desc, category, diff, rate);
                        if (controller.addSkill(newSkill)) {
                            System.out.println("Skill added successfully!");
                        }
                        break;

                    case "0":
                        System.out.println("Exiting SkillLedger...");
                        scanner.close();
                        return;

                    default:
                        System.out.println("Invalid option. Please choose 0-5.");
                }
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input format: " + e.getMessage());
            }
        }
    }
}