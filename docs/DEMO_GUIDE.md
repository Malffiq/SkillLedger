# SkillLedger — 15-Minute Presentation & Live Demo Guide

Aligned with **BITP 3113 Project Guidelines (Section 6.6)**:
1. System Overview
2. System Demonstration
3. Explanation of Key Functionalities

---

## Pre-Demo Checklist
- [ ] MySQL / MariaDB is running and `skillledger_db` is imported from `database/skillledger_db.sql`.
- [ ] `config/db.properties` matches your local MySQL credentials.
- [ ] All 5 JARs exist in `lib/`.
- [ ] Run `util.SkillLedgerSelfTest` once beforehand to confirm everything passes.
- [ ] Keep `ADMIN001` and `B032610855` / `B032610854` ready (password: `password123`).

---

## Suggested Time Breakdown (15 Minutes Total)

### 1. System Overview (2 min) — *Presenter A*
- **Problem:** Informal campus messaging groups lack trust, fair reciprocity, and tracking for peer tutoring.
- **Solution:** **SkillLedger** — a cashless, Time-Credit tutoring platform with an atomic escrow ledger, QR attendance verification, reciprocal matchmaking, analytics, and PDF mentoring transcripts.
- **Users:** **Students** (both learner & tutor) and **Administrators**.

### 2. Architecture & OOP Highlights (3 min) — *Presenter B*
- Show package structure: `model/`, `dao/`, `controller/`, `view/`, `util/`.
- Highlight **Inheritance & Polymorphism:** `User` → `Student` / `Admin` (`getDashboardTitle()`, `canManageAllUsers()`).
- Highlight **Strategy Pattern:** `CreditPricingStrategy` interface → `WeightedCreditCalculator`.
- Highlight **Data Integrity:** Soft deletes (`is_deleted`), SHA-256 hashing (`PasswordUtil`), externalized DB config, and JDBC atomic transactions (`setAutoCommit(false)` + `FOR UPDATE`).
- Name the 3 third-party libraries: **ZXing**, **OpenPDF**, **JFreeChart**.

### 3. Live System Demonstration (8 min) — *Split Evenly*

#### Part A — Student Flow (*Presenter A*, ~4 min)
1. **Login / Register:** Sign in as `B032610854` (Eugene, password `password123`). Point out the live header showing Role, Tier, Rep, Available, and Escrow credits.
2. **Search & Filter:** In **Skill Marketplace**, filter by keyword/category/difficulty/tier.
3. **Add & Edit Skill:** Click **+ Add Skill** to create a listing, then **Edit Selected** to update it, and **View Details**.
4. **Smart Reciprocal Matchmaking:** Open **Smart Matches** tab. Explain why a **Direct Mutual Swap** ranks at 95–100%.
5. **Weighted Credit Booking & Escrow Hold:** Select a skill and click **Book Session**. Change the duration to show the live formula preview (`baseRate × hours × difficulty × tier`), then click **Book & Hold Credits**. Point out the header balance moving from Available → Escrow and the new `ESCROW_HOLD` ledger entry.

#### Part B — Tutor, QR, Cancel, Reports & Admin Flow (*Presenter B*, ~4 min)
6. **Confirm & ZXing QR Pass:** Log in as the tutor (or `ADMIN001`). In **Bookings**, select the `PENDING` booking → **Confirm Booking**. Show the generated **ZXing QR Attendance Pass** and click **Save QR as PNG**.
7. **Verify QR & Escrow Release:** Select the `CONFIRMED` booking → **Verify QR & Complete** → **Scan QR from PNG...** to auto-fill the token, rate the tutor, and submit. Show the `SPEND` + `EARN` entries in **Credit Ledger** and updated balances/tier/reputation.
8. **Cancel & Refund:** Book a quick session (or use a `PENDING` one) → **Cancel & Refund** to demonstrate atomic `REFUND`.
9. **Visual Analytics & PDF Transcript:** Open **Analytics & Reports** to show the 4 KPI cards, **JFreeChart** bar & pie charts, and click **Export PDF Transcript** to open the generated A4 **OpenPDF** report.
10. **Admin Soft Delete & Restore:** Open **User Management** / **Skill Marketplace** with **Show Deleted** checked. Show soft-deleting and restoring a listing or account (preserving historical ledger data).

### 4. Wrap-Up & Q&A (2 min) — *Both*
- Recap guideline compliance (4 normalized tables, MVC + DAO, full CRUD + Soft Delete, Calculation Module, 3 external libraries, innovative features).
- Briefly mention `util.SkillLedgerSelfTest` confirming automated checks across core modules.
