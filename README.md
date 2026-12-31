# SkillLedger: Peer-to-Peer Campus Time-Credit Tutoring Application

> A peer-to-peer campus time-credit tutoring platform built in Java using Object-Oriented Programming principles and the Model-View-Controller (MVC) + DAO architecture for **BITP 3113 (Object-Oriented Programming)** at **Universiti Teknikal Malaysia Melaka (UTeM)**.

---

## 📋 Table of Contents
- [Overview](#-overview)
- [Team Members](#-team-members)
- [Key Features](#-key-features)
- [BITP 3113 OOP & Guideline Mapping](#-bitp-3113-oop--guideline-mapping)
- [System Architecture & Tech Stack](#-system-architecture--tech-stack)
- [Database Schema](#-database-schema)
- [Getting Started](#-getting-started)
- [Demo Accounts](#-demo-accounts)
- [Verification & Self-Test](#-verification--self-test)
- [Project Status](#-project-status)

---

## 📖 Overview

**SkillLedger** replaces informal messaging groups and manual tracking of peer help with a centralized, cashless campus tutoring platform. Students earn **Time-Credits** by teaching subjects they excel in (e.g., *Programming & Software*, *Mathematics & Engineering*, *Multimedia & Design*) and spend those credits to book micro-tutoring sessions in subjects where they need assistance.

An integrated **atomic escrow credit ledger** holds credits during active bookings until in-person attendance is verified via QR code, ensuring fair reciprocity and preventing double-spending or no-show losses.

---

## 👥 Team Members

| Name | Matric Number | Course / Section |
| :--- | :--- | :--- |
| **Muhammad Jamal Affiq Bin Athekur Rahman** | `B032610855` | BITP 3113 — Object-Oriented Programming |
| **Eugene Raj A/L Alvin Peter** | `B032610854` | BITP 3113 — Object-Oriented Programming |

---

## ✨ Key Features

### Core Functionalities (CRUD & OOP)
- **Authentication & Role-Based Access:** Login/Registration screen with SHA-256 password hashing and polymorphic **Student** vs. **Admin** dashboards (`10.00` starter Time-Credits granted atomically on signup).
- **Skill Marketplace CRUD:** Create, view details, **search/filter** (keyword, category, difficulty, tutor tier), **update/edit** (owner or admin), **soft-delete**, and Admin **restore**.
- **Weighted Time-Credit & Atomic Escrow Engine:** Dynamically calculates session cost (`base_rate × hours × difficulty_multiplier × tier_multiplier`), locks credits with JDBC row locking (`FOR UPDATE`), and safely releases (`SPEND` + `EARN`) or refunds (`REFUND`) on completion/cancellation.
- **Admin User Management:** Search users, toggle deleted accounts, soft-delete, and restore accounts.

### Innovative Features & Third-Party Libraries
- **Smart Reciprocal Matchmaking:** Automatically ranks **Direct Mutual Swaps** (95–100%), **Complementary Category Swaps** (75–90%), and **Recommended Peer Tutors** (60–75%) with one-click booking.
- **QR-Code Attendance Verification (ZXing):** Generates scannable QR attendance passes on booking confirmation, exports passes as PNG, and decodes PNG QR codes to verify attendance before releasing escrow credits.
- **Reputation Scoring & Tier Progression:** Weighted tutor rating updates (1.0–5.0) and automatic tier upgrades (`BRONZE` → `SILVER` at 3 completed sessions, `GOLD` at 6 completed sessions).
- **PDF Peer-Mentor Transcript & Credit Statement (OpenPDF):** Exports styled A4 PDF reports with profile, mentoring impact summary, session history, and immutable ledger table.
- **Visual Analytics Dashboard (JFreeChart):** KPI summary cards paired with live Time-Credits Bar Chart and Active Skills by Category Pie Chart.

---

## ✅ BITP 3113 OOP & Guideline Mapping

| Guideline Requirement | How SkillLedger Satisfies It |
| :--- | :--- |
| **Database Design (≥ 4 tables)** | 4 normalized InnoDB tables (`users`, `skills`, `bookings`, `credit_transactions`) with FKs, enums, and soft-delete flags. |
| **MVC Architecture** | Strict separation into `model/`, `view/`, `controller/`, `dao/`, and `util/`. |
| **OOP Principles** | Inheritance & polymorphism (`User` → `Student`, `Admin`), Strategy Pattern (`CreditPricingStrategy` → `WeightedCreditCalculator`), encapsulation with `BigDecimal` & enums. |
| **GUI** | Role-based Java Swing Nimbus UI with non-editable `JTable`s, modal dialogs (`EditSkillDialog`, `BookSkillDialog`, QR Pass dialog), and live header balance updates. |
| **Core Features** | **Search/Filter**, **Soft Delete** (+ Admin Restore), **Update/Edit**, and **View/Display** across joined records. |
| **Calculation Module** | `WeightedCreditCalculator` + atomic JDBC escrow hold, release, and refund calculations. |
| **Third-Party Libraries** | **ZXing** (QR encode/decode), **OpenPDF** (PDF transcripts), **JFreeChart** (analytics charts), plus **MySQL Connector/J**. |
| **Innovative Features** | Smart Reciprocal Matchmaking, QR attendance verification, Reputation/Tier progression, and live visual analytics. |

---

## 🏗️ System Architecture & Tech Stack

```text
SkillLedger/
├── config/
│   ├── db.properties.example   # Template for local MySQL credentials
│   └── db.properties           # Local DB config (gitignored)
├── database/
│   └── skillledger_db.sql      # Schema & reconciled seed data
├── docs/
│   └── DEMO_GUIDE.md           # 15-minute presentation & live demo script
├── lib/                        # External JAR dependencies (see below)
├── src/
│   ├── model/                  # User, Student, Admin, Skill, Booking, CreditTransaction, SwapMatch
│   ├── dao/                    # UserDAO, SkillDAO, BookingDAO, TransactionDAO
│   ├── controller/             # AuthController, SkillLedgerController, CreditPricingStrategy,
│   │                           # WeightedCreditCalculator, MatchmakingEngine
│   ├── view/                   # Main, LoginFrame, SkillLedgerFrame, EditSkillDialog, BookSkillDialog
│   └── util/                   # DBConnection, PasswordUtil, QRCodeUtil, PDFExporter,
│                               # ChartHelper, SkillLedgerSelfTest
└── README.md
```

### Dependencies (`lib/`)
- `mysql-connector-j-26.10.0.jar` — MySQL JDBC driver
- `zxing-core-3.5.3.jar` & `zxing-javase-3.5.3.jar` — QR code generation and decoding
- `openpdf-1.3.39.jar` — A4 PDF Peer-Mentor Transcript export
- `jfreechart-1.5.4.jar` — Time-Credit Bar Chart & Skill Category Pie Chart

> **Note:** Because `*.jar` is excluded by `.gitignore`, ensure all 5 JARs above are placed in `lib/` (they are already pre-configured in `.idea/libraries/` for IntelliJ IDEA).

---

## 🗄️ Database Schema

1. `users` — Student/admin profiles, SHA-256 `password_hash`, `reputation_score`, `tutor_tier`, `available_credits`, `escrow_credits`, and `is_deleted`.
2. `skills` — Skill offerings, categories, difficulty levels, `base_credit_rate`, and `is_deleted`.
3. `bookings` — Learner-tutor session requests, scheduled times, calculated credits, unique `qr_token`, `is_qr_verified`, and status (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`).
4. `credit_transactions` — Immutable audit ledger (`STARTER_BONUS`, `ESCROW_HOLD`, `EARN`, `SPEND`, `REFUND`, `ADMIN_ADJUST`).

---

## 🚀 Getting Started

### Prerequisites
- **JDK 17** or higher
- **MySQL Server / MariaDB** (e.g., XAMPP)
- **IntelliJ IDEA** (or CLI `javac`/`java`)

### Setup Steps
1. **Clone the repository:**
   ```bash
   git clone https://github.com/<your-username>/SkillLedger.git
   cd SkillLedger
   ```
2. **Import the database:**
   - Create a database named `skillledger_db`.
   - Import `database/skillledger_db.sql` via phpMyAdmin, MySQL Workbench, or CLI.
3. **Configure database credentials:**
   - Copy `config/db.properties.example` to `config/db.properties` and update `db.url`, `db.user`, and `db.password` if needed.
4. **Verify dependencies in `lib/`:**
   - Confirm the 5 JARs listed above are present in `lib/`.
5. **Run the application:**
   - **IntelliJ IDEA:** Run `view.Main`.
   - **CLI (Windows PowerShell):**
     ```powershell
     java -cp "out/production/SkillLedger;lib/*" view.Main
     ```

---

## 🔑 Demo Accounts

All seeded accounts share the password **`password123`**:

| Role | Matric No | Name | Seeded Available / Escrow |
| :--- | :--- | :--- | :--- |
| **Student** | `B032610855` | Muhammad Jamal Affiq Bin Athekur Rahman | `3.75` / `3.75` |
| **Student** | `B032610854` | Eugene Raj A/L Alvin Peter | `8.00` / `2.00` |
| **Student** | `B032610890` | Aina Sofea Binti Roslan | `12.50` / `0.00` |
| **Student** | `B032610912` | Daniel Lim Wei Jie | `10.00` / `0.00` |
| **Admin** | `ADMIN001` | Dr. Noraniza Binti Md Jani | `15.00` / `0.00` |

---

## 🧪 Verification & Self-Test

Run the standalone, non-destructive self-test suite (tests password hashing, OOP polymorphism, weighted credit math, matchmaking, ZXing QR round-trip, OpenPDF export, and JFreeChart rendering):

```powershell
java "-Djava.awt.headless=true" -cp "out/production/SkillLedger;lib/*" util.SkillLedgerSelfTest
```

For the live presentation checklist, see [docs/DEMO_GUIDE.md](docs/DEMO_GUIDE.md).

---

## 📌 Project Status

- [x] Project Proposal & System Architecture Planning
- [x] Database Schema & Reconciled Seed Data (`skillledger_db.sql`)
- [x] Phase 1: MVC/DAO Refactor, Externalized DB Config & Role-Based Authentication
- [x] Phase 2: Core CRUD (Search/Filter, Update/Edit, Soft Delete & Admin Restore)
- [x] Phase 3: Weighted Time-Credit Calculator & Atomic Escrow Booking Lifecycle
- [x] Phase 4: Third-Party Integrations (ZXing QR, OpenPDF, JFreeChart) & Smart Matchmaking
- [x] Phase 5: Automated Self-Test Suite, Documentation & Demo Guide
