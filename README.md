# SkillLedger: Peer-to-Peer Campus Time-Credit Tutoring Application

> A peer-to-peer campus time-credit tutoring platform built in Java using Object-Oriented Programming principles and the Model-View-Controller (MVC) architecture for **BITP 3113 (Object-Oriented Programming)** at **Universiti Teknikal Malaysia Melaka (UTeM)**.

---

## 📋 Table of Contents
- [Overview](#-overview)
- [Team Members](#-team-members)
- [Key Features](#-key-features)
- [System Architecture & Tech Stack](#-system-architecture--tech-stack)
- [Database Schema](#-database-schema)
- [Getting Started](#-getting-started)
- [Project Status](#-project-status)

---

## 📖 Overview

**SkillLedger** replaces informal messaging groups and manual tracking of peer help with a centralized, cashless campus tutoring platform. Students earn **Time-Credits** by teaching subjects they excel in (e.g., *Programming & Software*, *Mathematics & Engineering*, *Multimedia & Design*) and spend those credits to book micro-tutoring sessions in subjects where they need assistance.

An integrated **escrow credit ledger** holds credits during active bookings until in-person attendance is verified via QR code, ensuring fair reciprocity and preventing double-spending or no-show losses.

---

## 👥 Team Members

| Name | Matric Number | Course / Section |
| :--- | :--- | :--- |
| **Muhammad Jamal Affiq Bin Athekur Rahman** | `B032610855` | BITP 3113 — Object-Oriented Programming |
| **Eugene Raj A/L Alvin Peter** | `B032610854` | BITP 3113 — Object-Oriented Programming |

---

## ✨ Key Features

### Core Functionalities (CRUD & OOP)
- **Role-Based Access:** Separate interfaces and permissions for **Students (Learner & Tutor)** and **Administrators**.
- **Skill Listing Management:** Create, view, search/filter, update/edit, and **soft-delete** tutoring listings by subject category, difficulty level, and tutor tier.
- **Weighted Time-Credit & Escrow Calculation:** Dynamically calculates session credit costs based on duration, skill difficulty, and tutor rating, locking credits in escrow until session completion.

### Innovative Features
- **Smart Reciprocal Matchmaking:** Automatically highlights direct two-way skill swaps where two students can teach each other their desired subjects.
- **QR-Code Attendance Verification:** Generates unique QR session tokens upon booking confirmation to verify in-person attendance before releasing escrow credits.
- **Reputation Scoring & Tier Progression:** Tutors earn reputation points from completed sessions and reviews to unlock **Bronze**, **Silver**, and **Gold** tiers.
- **PDF Peer-Mentor Transcript & Analytics:** Exports downloadable official PDF mentoring transcripts and monthly credit statements, paired with visual credit and category charts.

---

## 🏗️ System Architecture & Tech Stack

This project strictly follows the **Model-View-Controller (MVC)** design pattern:

```text
SkillLedger/
├── src/
│   ├── model/          # Data entities (User, Skill, Booking, Transaction) & DAO classes
│   ├── view/           # Java GUI components (Student Dashboard, Admin Panel, Modals)
│   ├── controller/     # Business logic, Escrow calculator, Matchmaking & Event handlers
│   └── util/           # Database connection, QR generator, PDF exporter, Chart helpers
├── database/           # SQL schema & seed scripts
└── README.md
```

### Libraries & Dependencies
- **Language:** Java (JDK 17+)
- **Architecture:** Model-View-Controller (MVC)
- **Database:** Relational Database (MySQL / SQLite via JDBC)
- **Third-Party Libraries:**
  - **OpenPDF** — Generates downloadable PDF Peer-Mentor Transcripts and Time-Credit ledger statements.
  - **ZXing (Zebra Crossing)** — Generates unique QR session tokens for in-person attendance verification.
  - **JFreeChart / XChart** — Renders visual charts of earned vs. spent Time-Credits and popular skill categories.

---

## 🗄️ Database Schema

Designed with normalized relational tables supporting **Soft Delete** (`is_deleted` / status flags) to preserve historical ledger integrity:

1. `users` — Stores student/admin profiles, credentials, reputation scores, tiers, and available/escrow credit balances.
2. `skills` — Stores skill offerings, categories, difficulty levels, base rates, and soft-delete flags.
3. `bookings` — Tracks learner-tutor session requests, scheduled times, QR verification tokens, and session statuses (`Pending`, `Confirmed`, `Completed`, `Cancelled`).
4. `credit_transactions` — Logs immutable audit trails of earned, spent, escrowed, and released Time-Credits.

---

## 🚀 Getting Started

### Prerequisites
- Java Development Kit (JDK 17 or higher)
- MySQL Server (or SQLite)
- Maven / IDE (IntelliJ IDEA, Eclipse, or NetBeans)

### Installation
1. **Clone the repository:**
   ```bash
   git clone https://github.com/<your-username>/SkillLedger.git
   cd SkillLedger
   ```
2. **Set up the database:**
   - Import the SQL schema script located in `/database/skillledger.sql` into your local database server.
   - Update your database credentials in the configuration file (do not commit real passwords to version control).
3. **Install dependencies:**
   - Ensure `OpenPDF`, `ZXing`, `JFreeChart`/`XChart`, and your JDBC driver are resolved via `pom.xml` or added to your project classpath.
4. **Run the application:**
   - Launch the main entry class from your IDE.

---

## 📌 Project Status

- [x] Project Proposal & System Architecture Planning
- [x] Database Schema & ERD Implementation
- [ ] Core MVC Scaffolding & User Authentication
- [ ] Skill CRUD (Search, Update, Soft Delete) & Escrow Calculation
- [ ] Third-Party Integrations (ZXing QR, OpenPDF, Charts)
- [ ] Testing & Final Presentation