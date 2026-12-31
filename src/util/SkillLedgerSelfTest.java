package util;

import controller.CreditPricingStrategy;
import controller.MatchmakingEngine;
import controller.WeightedCreditCalculator;
import model.Admin;
import model.Booking;
import model.CreditTransaction;
import model.Skill;
import model.Student;
import model.SwapMatch;
import model.User;
import org.jfree.chart.JFreeChart;

import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Standalone non-destructive self-test suite covering password hashing, OOP polymorphism,
 * weighted credit calculations, matchmaking, ZXing QR round-trip, OpenPDF export, and JFreeChart.
 * Run with: {@code java -Djava.awt.headless=true -cp "out/production/SkillLedger;lib/*" util.SkillLedgerSelfTest}
 */
public class SkillLedgerSelfTest {

    public static void main(String[] args) throws Exception {
        testPasswordUtil();
        testUserPolymorphism();
        testWeightedCreditCalculator();
        testMatchmakingEngine();
        testThirdPartyIntegrations();
        System.out.println("\nALL 7 SKILLLEDGER SELF-TEST GROUPS PASSED!");
    }

    private static void testPasswordUtil() {
        String expectedDemoHash = "ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f";
        String actualHash = PasswordUtil.hashPassword("password123");
        assertTrue(expectedDemoHash.equals(actualHash), "SHA-256 hash of password123 mismatch");
        assertTrue(PasswordUtil.verifyPassword("password123", expectedDemoHash), "Valid password rejected");
        assertTrue(!PasswordUtil.verifyPassword("wrongPassword", expectedDemoHash), "Invalid password accepted");
        assertTrue(!PasswordUtil.verifyPassword(null, expectedDemoHash), "Null password accepted");
        assertTrue(!PasswordUtil.verifyPassword("", expectedDemoHash), "Empty password accepted");
        assertTrue(!PasswordUtil.verifyPassword("password123", ""), "Empty hash accepted");
        assertTrue(PasswordUtil.verifyPassword("temp_hash_demo", "temp_hash_demo"),
                "Legacy temp_hash_ compatibility failed");
        System.out.println("[PASS] 1. PasswordUtil (SHA-256 hashing, verification, null/empty guards)");
    }

    private static void testUserPolymorphism() {
        User student = new Student("Ali Bin Abu", "B032610001", "ali@student.utem.edu.my", "hash");
        User admin = new Admin("Dr. Admin", "ADMIN001", "admin@utem.edu.my", "hash");

        assertTrue(!student.canManageAllUsers(), "Student should not manage all users");
        assertTrue(admin.canManageAllUsers(), "Admin must manage all users");
        assertTrue(student.getDashboardTitle().contains("Student"), "Student dashboard title mismatch");
        assertTrue(admin.getDashboardTitle().contains("Admin"), "Admin dashboard title mismatch");
        assertTrue(student.getRole() == User.Role.STUDENT, "Student role mismatch");
        assertTrue(admin.getRole() == User.Role.ADMIN, "Admin role mismatch");
        System.out.println("[PASS] 2. OOP Polymorphism (User -> Student / Admin)");
    }

    private static void testWeightedCreditCalculator() {
        CreditPricingStrategy calc = new WeightedCreditCalculator();

        Skill beginner = new Skill(1, "Intro", "", "Prog", Skill.Difficulty.BEGINNER, new BigDecimal("2.00"));
        Skill inter = new Skill(1, "SQL", "", "Prog", Skill.Difficulty.INTERMEDIATE, new BigDecimal("2.50"));
        Skill adv = new Skill(1, "ML", "", "AI", Skill.Difficulty.ADVANCED, new BigDecimal("3.00"));

        assertBigDecimalEquals("1.00", calc.calculateSessionCredits(beginner, User.TutorTier.BRONZE, new BigDecimal("0.50")),
                "BEGINNER/BRONZE 0.50hr");
        assertBigDecimalEquals("4.95", calc.calculateSessionCredits(inter, User.TutorTier.SILVER, new BigDecimal("1.50")),
                "INTERMEDIATE/SILVER 1.50hr");
        assertBigDecimalEquals("5.63", calc.calculateSessionCredits(adv, User.TutorTier.GOLD, new BigDecimal("1.00")),
                "ADVANCED/GOLD 1.00hr");

        String explanation = calc.explainCalculation(inter, User.TutorTier.SILVER, new BigDecimal("1.50"));
        assertTrue(explanation.contains("4.95 credits") && explanation.contains("INTERMEDIATE") && explanation.contains("SILVER"),
                "Unexpected explanation string: " + explanation);

        assertThrowsIllegalArg(() -> calc.calculateSessionCredits(beginner, User.TutorTier.BRONZE, BigDecimal.ZERO),
                "0 duration should be rejected");
        assertThrowsIllegalArg(() -> calc.calculateSessionCredits(beginner, User.TutorTier.BRONZE, new BigDecimal("8.50")),
                ">8.00 duration should be rejected");

        Skill badRate = new Skill(1, "Bad", "", "Prog", Skill.Difficulty.BEGINNER, new BigDecimal("-1.00"));
        assertThrowsIllegalArg(() -> calc.calculateSessionCredits(badRate, User.TutorTier.BRONZE, new BigDecimal("1.00")),
                "Negative rate should be rejected");

        System.out.println("[PASS] 3. WeightedCreditCalculator (multipliers, HALF_UP rounding, validation)");
    }

    private static void testMatchmakingEngine() {
        Student learner = new Student("Ali Bin Abu", "B032610001", "ali@student.utem.edu.my", "hash");
        learner.setUserId(1);
        learner.setAvailableCredits(new BigDecimal("10.00"));

        Skill mySkill = new Skill(1, "Java OOP", "", "Programming", Skill.Difficulty.BEGINNER, new BigDecimal("2.00"));
        mySkill.setSkillId(10);
        mySkill.setTutorName("Ali Bin Abu");
        mySkill.setTutorTier(User.TutorTier.BRONZE);

        Skill mutualSkill = new Skill(2, "Calculus Clinic", "", "Mathematics", Skill.Difficulty.INTERMEDIATE, new BigDecimal("2.50"));
        mutualSkill.setSkillId(20);
        mutualSkill.setTutorName("Siti Aminah");
        mutualSkill.setTutorTier(User.TutorTier.GOLD);

        Skill compSkill = new Skill(3, "UI/UX Design", "", "Design", Skill.Difficulty.BEGINNER, new BigDecimal("2.00"));
        compSkill.setSkillId(30);
        compSkill.setTutorName("Danial");
        compSkill.setTutorTier(User.TutorTier.SILVER);

        Skill sameCatSkill = new Skill(4, "Python Basics", "", "Programming", Skill.Difficulty.BEGINNER, new BigDecimal("1.50"));
        sameCatSkill.setSkillId(40);
        sameCatSkill.setTutorName("Mei Ling");
        sameCatSkill.setTutorTier(User.TutorTier.BRONZE);

        Booking incoming = new Booking(10, 2, 1, LocalDateTime.now().plusDays(1), new BigDecimal("1.00"), new BigDecimal("2.00"));
        incoming.setBookingId(99);
        incoming.setStatus(Booking.Status.CONFIRMED);

        MatchmakingEngine engine = new MatchmakingEngine();
        List<SwapMatch> matches = engine.findMatches(
                learner,
                Arrays.asList(mySkill, mutualSkill, compSkill, sameCatSkill),
                Collections.singletonList(incoming)
        );

        assertTrue(matches.size() == 3, "Expected 3 matches (excluding self), got " + matches.size());
        assertTrue("Direct Mutual Swap".equals(matches.get(0).getMatchType()) && matches.get(0).getMatchScore() >= 95,
                "Expected Direct Mutual Swap >= 95% first");
        assertTrue("Complementary Swap".equals(matches.get(1).getMatchType())
                        && matches.get(1).getMatchScore() >= 75 && matches.get(1).getMatchScore() <= 90,
                "Expected Complementary Swap (75-90%) second");
        assertTrue("Recommended Tutor".equals(matches.get(2).getMatchType())
                        && matches.get(2).getMatchScore() >= 60 && matches.get(2).getMatchScore() <= 75,
                "Expected Recommended Tutor (60-75%) third");
        assertTrue(matches.get(0).getMatchScore() >= matches.get(1).getMatchScore()
                        && matches.get(1).getMatchScore() >= matches.get(2).getMatchScore(),
                "Matches must be sorted descending by score");
        System.out.println("[PASS] 4. MatchmakingEngine (mutual swap, complementary, recommended, sorting)");
    }

    private static void testThirdPartyIntegrations() throws Exception {
        Path tempDir = Files.createTempDirectory("skillledger_selftest");
        Path qrFile = tempDir.resolve("qr_test.png");
        File pdfFile = tempDir.resolve("transcript_test.pdf").toFile();

        try {
            // 5. ZXing QR round-trip
            String token = "QR-SL-20261231-SELFTEST-01";
            QRCodeUtil.saveQRCodePng(token, qrFile, 300);
            String decoded = QRCodeUtil.decodeQRCodeImage(qrFile.toFile());
            assertTrue(token.equals(decoded), "QR round-trip mismatch: " + decoded);
            System.out.println("[PASS] 5. ZXing QRCodeUtil (encode PNG + decode round-trip)");

            // Sample records for PDF & charts
            Student user = new Student("Muhammad Jamal Affiq", "B032610855", "b032610855@student.utem.edu.my", "hash");
            user.setUserId(1);
            user.setAvailableCredits(new BigDecimal("10.00"));
            Skill skill = new Skill(1, "Java OOP", "Collections & MVC", "Programming", Skill.Difficulty.BEGINNER, new BigDecimal("2.00"));
            skill.setSkillId(17);
            skill.setTutorName(user.getFullName());
            skill.setTutorTier(User.TutorTier.SILVER);
            Booking booking = new Booking(17, 2, 1, LocalDateTime.now().plusDays(1), new BigDecimal("1.00"), new BigDecimal("2.00"));
            booking.setBookingId(1);
            booking.setStatus(Booking.Status.COMPLETED);
            booking.setQrVerified(true);
            booking.setSkillTitle(skill.getTitle());
            booking.setLearnerName("Eugene Raj");
            booking.setTutorName(user.getFullName());
            CreditTransaction tx = new CreditTransaction(1, 1, new BigDecimal("2.00"), CreditTransaction.TransactionType.EARN, "Self-test earn");
            tx.setTransactionId(1);
            tx.setCreatedAt(LocalDateTime.now());

            // 6. OpenPDF export
            PDFExporter.exportPeerMentorTranscript(
                    user,
                    Collections.singletonList(skill),
                    Collections.singletonList(booking),
                    Collections.singletonList(tx),
                    pdfFile
            );
            byte[] pdfBytes = Files.readAllBytes(pdfFile.toPath());
            String pdfHeader = new String(pdfBytes, 0, Math.min(5, pdfBytes.length), StandardCharsets.US_ASCII);
            assertTrue(pdfBytes.length > 500 && "%PDF-".equals(pdfHeader), "Invalid PDF generated");
            System.out.println("[PASS] 6. OpenPDF PDFExporter (" + pdfBytes.length + " bytes, header=%PDF-)");

            // 7. JFreeChart bar & pie rendering
            JFreeChart bar = ChartHelper.createCreditSummaryChart("Credits", Collections.singletonList(tx));
            JFreeChart pie = ChartHelper.createCategoryDistributionChart("Categories", Collections.singletonList(skill));
            BufferedImage barImg = bar.createBufferedImage(400, 300);
            BufferedImage pieImg = pie.createBufferedImage(400, 300);
            assertTrue(barImg.getWidth() == 400 && barImg.getHeight() == 300, "Bar chart dimensions mismatch");
            assertTrue(pieImg.getWidth() == 400 && pieImg.getHeight() == 300, "Pie chart dimensions mismatch");
            System.out.println("[PASS] 7. JFreeChart ChartHelper (bar & pie BufferedImage rendering)");
        } finally {
            Files.deleteIfExists(qrFile);
            Files.deleteIfExists(pdfFile.toPath());
            Files.deleteIfExists(tempDir);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("ASSERTION FAILED: " + message);
        }
    }

    private static void assertBigDecimalEquals(String expected, BigDecimal actual, String label) {
        if (actual == null || actual.compareTo(new BigDecimal(expected)) != 0) {
            throw new AssertionError("ASSERTION FAILED [" + label + "]: expected " + expected + ", got " + actual);
        }
    }

    private static void assertThrowsIllegalArg(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("ASSERTION FAILED: " + message);
    }
}
