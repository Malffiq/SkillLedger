-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 03, 2026 at 11:22 AM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `skillledger_db`
--

-- --------------------------------------------------------

--
-- Table structure for table `bookings`
--

CREATE TABLE `bookings` (
  `booking_id` int(11) NOT NULL,
  `skill_id` int(11) NOT NULL,
  `learner_id` int(11) NOT NULL,
  `tutor_id` int(11) NOT NULL,
  `session_datetime` datetime NOT NULL,
  `duration_hours` decimal(4,2) NOT NULL,
  `calculated_credits` decimal(8,2) NOT NULL,
  `status` enum('PENDING','CONFIRMED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  `qr_token` varchar(64) DEFAULT NULL,
  `is_qr_verified` tinyint(1) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `bookings`
--

INSERT INTO `bookings` (`booking_id`, `skill_id`, `learner_id`, `tutor_id`, `session_datetime`, `duration_hours`, `calculated_credits`, `status`, `qr_token`, `is_qr_verified`, `created_at`) VALUES
(9, 17, 2, 1, '2026-12-05 14:00:00', 1.00, 2.00, 'PENDING', NULL, 0, '2026-12-03 10:19:17'),
(10, 18, 1, 2, '2026-12-06 10:30:00', 1.50, 3.75, 'CONFIRMED', 'QR-SL-20261206-002', 0, '2026-12-03 10:19:17'),
(11, 19, 1, 3, '2026-11-28 16:00:00', 1.00, 2.50, 'COMPLETED', 'QR-SL-20261128-003', 1, '2026-12-03 10:19:17'),
(12, 17, 3, 1, '2026-11-25 09:00:00', 1.00, 2.00, 'CANCELLED', NULL, 0, '2026-12-03 10:19:17');

-- --------------------------------------------------------

--
-- Table structure for table `credit_transactions`
--

CREATE TABLE `credit_transactions` (
  `transaction_id` int(11) NOT NULL,
  `user_id` int(11) NOT NULL,
  `booking_id` int(11) DEFAULT NULL,
  `amount` decimal(8,2) NOT NULL,
  `transaction_type` enum('STARTER_BONUS','ESCROW_HOLD','EARN','SPEND','REFUND','ADMIN_ADJUST') NOT NULL,
  `remarks` varchar(255) DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `credit_transactions`
--

INSERT INTO `credit_transactions` (`transaction_id`, `user_id`, `booking_id`, `amount`, `transaction_type`, `remarks`, `created_at`) VALUES
(1, 1, NULL, 10.00, 'STARTER_BONUS', 'Initial student Time-Credit grant', '2026-12-03 10:20:45'),
(2, 2, NULL, 10.00, 'STARTER_BONUS', 'Initial student Time-Credit grant', '2026-12-03 10:20:45'),
(3, 3, NULL, 10.00, 'STARTER_BONUS', 'Initial student Time-Credit grant', '2026-12-03 10:20:45'),
(4, 2, 9, 2.00, 'ESCROW_HOLD', 'Held in escrow for pending Java OOP session', '2026-12-03 10:20:45'),
(5, 1, 10, 3.75, 'ESCROW_HOLD', 'Held in escrow for confirmed SQL Joins session', '2026-12-03 10:20:45'),
(6, 1, 11, 2.50, 'SPEND', 'Spent credits on completed Calculus session', '2026-12-03 10:20:45'),
(7, 3, 11, 2.50, 'EARN', 'Earned credits for completed Calculus session', '2026-12-03 10:20:45'),
(8, 5, NULL, 5.00, 'ADMIN_ADJUST', 'Sample admin ledger adjustment', '2026-12-03 10:20:45');

-- --------------------------------------------------------

--
-- Table structure for table `skills`
--

CREATE TABLE `skills` (
  `skill_id` int(11) NOT NULL,
  `tutor_id` int(11) NOT NULL,
  `title` varchar(120) NOT NULL,
  `description` text DEFAULT NULL,
  `category` varchar(60) NOT NULL,
  `difficulty` enum('BEGINNER','INTERMEDIATE','ADVANCED') NOT NULL DEFAULT 'BEGINNER',
  `base_credit_rate` decimal(6,2) NOT NULL DEFAULT 1.00,
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `skills`
--

INSERT INTO `skills` (`skill_id`, `tutor_id`, `title`, `description`, `category`, `difficulty`, `base_credit_rate`, `is_deleted`, `created_at`) VALUES
(17, 1, 'Java OOP & Collections Basics', 'Classes, inheritance, polymorphism, and ArrayList/HashMap practice.', 'Programming & Software', 'BEGINNER', 2.00, 0, '2026-12-03 10:15:48'),
(18, 2, 'Relational Database & SQL Joins', 'ERD design, foreign keys, normalization, and MySQL queries.', 'Programming & Software', 'INTERMEDIATE', 2.50, 0, '2026-12-03 10:15:48'),
(19, 3, 'Calculus & Linear Algebra Clinic', 'Limits, derivatives, matrices, and step-by-step problem solving.', 'Mathematics & Engineering', 'INTERMEDIATE', 2.50, 0, '2026-12-03 10:15:48'),
(20, 4, 'Legacy UI Wireframe Critiques', 'Old sample listing kept to test soft-delete filtering.', 'Multimedia & Design', 'BEGINNER', 1.50, 1, '2026-12-03 10:15:48');

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `user_id` int(11) NOT NULL,
  `full_name` varchar(100) NOT NULL,
  `matric_no` varchar(20) NOT NULL,
  `email` varchar(100) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` enum('STUDENT','ADMIN') NOT NULL DEFAULT 'STUDENT',
  `available_credits` decimal(8,2) NOT NULL DEFAULT 10.00,
  `escrow_credits` decimal(8,2) NOT NULL DEFAULT 0.00,
  `reputation_score` decimal(3,2) NOT NULL DEFAULT 5.00,
  `tutor_tier` enum('BRONZE','SILVER','GOLD') NOT NULL DEFAULT 'BRONZE',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `users`
--

-- Demo password for all seeded accounts: password123 (stored as SHA-256 hex digest)
INSERT INTO `users` (`user_id`, `full_name`, `matric_no`, `email`, `password_hash`, `role`, `available_credits`, `escrow_credits`, `reputation_score`, `tutor_tier`, `is_deleted`, `created_at`) VALUES
(1, 'Muhammad Jamal Affiq Bin Athekur Rahman', 'B032610855', 'b032610855@student.utem.edu.my', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'STUDENT', 3.75, 3.75, 5.00, 'BRONZE', 0, '2026-12-03 09:57:18'),
(2, 'Eugene Raj A/L Alvin Peter', 'B032610854', 'b032610854@student.utem.edu.my', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'STUDENT', 8.00, 2.00, 5.00, 'BRONZE', 0, '2026-12-03 09:59:01'),
(3, 'Aina Sofea Binti Roslan', 'B032610890', 'b032610890@student.utem.edu.my', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'STUDENT', 12.50, 0.00, 5.00, 'BRONZE', 0, '2026-12-03 10:00:03'),
(4, 'Daniel Lim Wei Jie', 'B032610912', 'b032610912@student.utem.edu.my', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'STUDENT', 10.00, 0.00, 5.00, 'BRONZE', 0, '2026-12-03 10:01:15'),
(5, 'Dr. Noraniza Binti Md Jani', 'ADMIN001', 'noraniza@utem.edu.my', 'ef92b778bafe771e89245b89ecbc08a44a4e166c06659911881f383d4473e94f', 'ADMIN', 15.00, 0.00, 5.00, 'BRONZE', 0, '2026-12-03 10:10:01');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `bookings`
--
ALTER TABLE `bookings`
  ADD PRIMARY KEY (`booking_id`),
  ADD UNIQUE KEY `qr_token` (`qr_token`),
  ADD KEY `fk_bookings_skill` (`skill_id`),
  ADD KEY `fk_bookings_learner` (`learner_id`),
  ADD KEY `fk_bookings_tutor` (`tutor_id`);

--
-- Indexes for table `credit_transactions`
--
ALTER TABLE `credit_transactions`
  ADD PRIMARY KEY (`transaction_id`),
  ADD KEY `fk_tx_user` (`user_id`),
  ADD KEY `fk_tx_booking` (`booking_id`);

--
-- Indexes for table `skills`
--
ALTER TABLE `skills`
  ADD PRIMARY KEY (`skill_id`),
  ADD KEY `fk_skills_tutor` (`tutor_id`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`user_id`),
  ADD UNIQUE KEY `matric_no` (`matric_no`),
  ADD UNIQUE KEY `email` (`email`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `bookings`
--
ALTER TABLE `bookings`
  MODIFY `booking_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=13;

--
-- AUTO_INCREMENT for table `credit_transactions`
--
ALTER TABLE `credit_transactions`
  MODIFY `transaction_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=9;

--
-- AUTO_INCREMENT for table `skills`
--
ALTER TABLE `skills`
  MODIFY `skill_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=21;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `user_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `bookings`
--
ALTER TABLE `bookings`
  ADD CONSTRAINT `fk_bookings_learner` FOREIGN KEY (`learner_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_bookings_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`skill_id`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_bookings_tutor` FOREIGN KEY (`tutor_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE;

--
-- Constraints for table `credit_transactions`
--
ALTER TABLE `credit_transactions`
  ADD CONSTRAINT `fk_tx_booking` FOREIGN KEY (`booking_id`) REFERENCES `bookings` (`booking_id`) ON DELETE SET NULL ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_tx_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE;

--
-- Constraints for table `skills`
--
ALTER TABLE `skills`
  ADD CONSTRAINT `fk_skills_tutor` FOREIGN KEY (`tutor_id`) REFERENCES `users` (`user_id`) ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
