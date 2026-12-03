# Revature Banking App (`rev-p1-banking-app`)

A terminal-based (TUI) banking application built in Java with polyglot persistence: **PostgreSQL (JDBC)** serves as the ACID system of record for users, accounts, balances, and money movement, while **MongoDB (MongoDB Java Driver)** stores employee-authored account notes, normalized tags, and employee activity audit logs.

---

## Table of Contents

- [Application Purpose](#application-purpose)
- [Features](#features)
  - [Customer Features](#customer-features)
  - [Employee Features](#employee-features)
- [Technologies Used](#technologies-used)
- [Project Architecture](#project-architecture)
- [PostgreSQL Database Design](#postgresql-database-design)
- [MongoDB Database Design](#mongodb-database-design)
- [Note Tag Format & Suggested Tags](#note-tag-format--suggested-tags)
- [Polyglot Persistence Rationale](#polyglot-persistence-rationale)
- [Cross-Database References & Consistency Strategy](#cross-database-references--consistency-strategy)
- [DAO Implementation](#dao-implementation)
- [Configuration](#configuration)
- [Creating & Seeding Employee Accounts](#creating--seeding-employee-accounts)
- [Setup & Run Instructions](#setup--run-instructions)
- [Keyboard Navigation](#keyboard-navigation)
- [Running Tests](#running-tests)
- [Known Limitations](#known-limitations)
- [Optional Enhancements Completed](#optional-enhancements-completed)

---

## Application Purpose

This application simulates an internal and customer-facing retail banking terminal. Customers can register, securely authenticate, open and close checking/savings accounts, deposit and withdraw funds, transfer money between accounts, and inspect their transaction history. Bank employees authenticate into a separate role-restricted workspace where they can search customers, inspect full account and transaction details, execute wire transfers with mandatory audit notes, freeze/unfreeze compromised accounts, maintain append-only tagged account notes, monitor open suspicious-activity flags, and audit employee activity logs.

---

## Features

### Customer Features
- **Registration & Secure Authentication**: Register with unique username, name, and password hashed via Spring Security's `DelegatingPasswordEncoder` (BCrypt by default).
- **Profile Management**: View and update username, first name, and last name from the customer dashboard (`ProfileManager`).
- **Bank Account Management**: Open `CHECKING` and `SAVING` accounts with Luhn-validated generated account numbers, view all owned accounts grouped by type with live balances and standing (`GOOD`, `FROZEN`, `CLOSED`), and close zero-balance accounts.
- **Deposits, Withdrawals & Transfers**:
  - Deposit and withdraw funds with validation ($0.01 minimum, $500,000 single-transaction limit, overdraft prevention).
  - Transfer funds between owned accounts or to another valid customer account (with Luhn check-digit feedback) executed in a JDBC transaction.
  - Operations on `FROZEN` or `CLOSED` accounts are rejected, and customers receive a clear notification when viewing a frozen account.
- **Transaction History**: Expandable date-grouped transaction tree showing timestamp, type, signed amount, resulting balance, and masked counterparty account numbers (last 4 digits for external accounts).
- **Role Isolation**: Customers cannot access employee tools, employee notes, or activity logs.

### Employee Features
- **Employee Dashboard**:
  - **Customer & User Search (`UserManager`)**: Search users live by ID, username, or name; sort by ID or username (`ASC`/`DESC`); filter by Customers, Employees, or **Flagged only** accounts.
  - **Open Suspicious-Activity Flags**: Displayed inline in the default dashboard and account views (`[FLAGGED]` indicators on users and accounts that have a `suspicious-activity` note with no newer `resolved` note).
  - **Cross-Account Notes Search (`NoteViewer`)**: Search and filter notes across all accounts by one or more tags (`ANY` or `ALL` match toggle), author (username/ID), and date range (`YYYY-MM-DD`), with direct navigation (`[OPEN ACCOUNT]`) to the associated account.
  - **Activity Logs (`LogViewer`)**: Inspect employee audit logs newest-first with filters for employee, action type, affected account/ID, and date range.
- **Customer Service Menu (`ServiceView`)**:
  - View customer details and all customer accounts with full account numbers and flag indicators.
  - **Freeze / Unfreeze Toggle**: Interactive toggle (`GOOD` / `FROZEN`) that opens a required note prompt explaining the freeze reason or review outcome.
  - **Wire Transfers**: Perform wire transfers on a customer's behalf with a mandatory explanation note and normalized tags (defaulting to `wire-transfer`).
  - **Account Notes & Suspicious-Activity Flagging**: Add append-only notes with multiple tags, see suggested and in-use tags while typing, and flag suspicious activity with optional links to specific transaction IDs.
- **Employee Account View (`AccountView`)**: View full account details, uncensored transaction history (with transaction IDs), account-scoped searchable notes (`NoteViewer`), and employee-only actions.
- **Automatic Activity Logging**: Significant employee actions (`VIEW_CUSTOMER_ACCOUNTS`, `WIRE_TRANSFER`, `FREEZE_ACCOUNT`, `UNFREEZE_ACCOUNT`, `CREATE_NOTE`) are automatically logged to MongoDB.

---

## Technologies Used

- **Java 21**
- **Apache Maven** (`banking-app/pom.xml`)
- **PostgreSQL** (`org.postgresql:postgresql` via JDBC)
- **MongoDB** (`org.mongodb:mongodb-driver-sync`)
- **TamboUI** (`dev.tamboui:tamboui-toolkit` & `tamboui-jline3-backend`) — terminal UI framework
- **Spring Security Crypto** (`org.springframework.security:spring-security-crypto`) — password hashing
- **dotenv-java** (`io.github.cdimascio:dotenv-java`) — externalized `.env` configuration
- **SLF4J + Logback** (`ch.qos.logback:logback-classic`) — rolling file logging (`logs/app.log`)
- **JUnit 6 (Jupiter) & Mockito 5** — unit testing without live databases

---

## Project Architecture

The codebase follows a layered architecture under `banking-app/src/main/java/com/lmgbgpatr`:

```text
com.lmgbgpatr
├── Main.java                      # Application entry point
├── ui/                            # Presentation Layer (TamboUI TUI)
│   ├── App.java / AppContext.java # Root ToolkitApp, service wiring, navigation
│   ├── Renderable.java            # Base UI helper (context + focus-aware tree styling)
│   ├── states/                    # AppState, ViewStack, ViewState, NotifyState, QueryCache
│   ├── views/                     # Screen/dialog views (Login, Dashboard, Service, Account,
│   │                              # Creation, Deposit, Withdraw, Transfer, CloseAccount, Note, Notify, Error)
│   └── widgets/                   # Reusable widgets
│       ├── AccountDetails.java, AccountManager.java, TxViewer.java
│       ├── dashboard/ProfileManager.java
│       ├── service/UserManager.java, UserDetails.java, NoteViewer.java, LogViewer.java
│       └── toolkit/Toolkit.java, custom/ToggleElement.java
├── service/                       # Service Layer (business rules, RBAC, tag normalization)
│   ├── AuthService.java           # Registration, login, profile updates, password hashing
│   ├── AccountService.java        # Open, close, freeze, unfreeze, Luhn validation
│   ├── TransactionService.java    # Deposits, withdrawals, transfers, balance/standing checks
│   ├── QueryService.java          # Role-scoped reads & customer counterparty masking
│   ├── NoteService.java           # Note creation, tag normalization, suggested/matching tags
│   ├── LogService.java            # Activity log creation
│   └── SessionContext.java        # Package-private active user session (ID, role, profile)
├── dao/                           # Data Access Layer
│   ├── DataAccessObject.java      # Shared generic DAO interface
│   ├── config/DatabaseConfig.java # PostgreSQL DataSource factory via .env
│   ├── UserDAO.java               # PostgreSQL JDBC DAO
│   ├── AccountDAO.java            # PostgreSQL JDBC DAO
│   ├── TransactionDAO.java        # PostgreSQL JDBC DAO
│   ├── NoteDAO.java               # MongoDB Driver DAO
│   ├── LogDAO.java                # MongoDB Driver DAO
│   └── TagDAO.java                # MongoDB Driver DAO
├── model/                         # Domain Records (User, Account, Transaction, Note, Log, Tag)
└── dto/                           # Enums & DTOs (UserLevel, UserData, AccountType,
                                   # AccountStanding, TransactionType, ServiceResult, Customer)
```

---

## PostgreSQL Database Design

The relational DDL script lives in [`Scripts/Rev Bank Script.sql`](Scripts/Rev%20Bank%20Script.sql).

### ER Diagram

```mermaid
erDiagram
    USERS ||--o{ ACCOUNTS : owns
    USERS |o--o{ TRANSACTIONS : "initiates (empid)"
    ACCOUNTS ||--o{ TRANSACTIONS : "originates (orgno)"
    ACCOUNTS ||--o{ TRANSACTIONS : "receives (destno)"

    USERS {
        serial id PK
        text username UK "NOT NULL"
        text password "NOT NULL (hashed)"
        text fname "DEFAULT 'John'"
        text lname "DEFAULT 'Doe'"
        text level "CHECK ('CUSTOMER', 'EMPLOYEE')"
    }

    ACCOUNTS {
        serial id PK
        integer custid FK "NOT NULL REFERENCES users(id)"
        bigint accno UK "NOT NULL, Luhn-checked default"
        text type "CHECK ('CHECKING', 'SAVING')"
        text standing "CHECK ('GOOD', 'FROZEN', 'CLOSED')"
        decimal balance "DECIMAL(17,2) DEFAULT 0.0"
    }

    TRANSACTIONS {
        serial id PK
        bigint orgno FK "NOT NULL REFERENCES accounts(accno)"
        bigint destno FK "NOT NULL REFERENCES accounts(accno)"
        decimal amount "DECIMAL(17,2) DEFAULT 0.0"
        decimal obal "DECIMAL(17,2) origin resulting balance"
        decimal dbal "DECIMAL(17,2) destination resulting balance"
        text type "CHECK ('TRANSFER', 'DEPOSIT', 'WITHDRAWAL')"
        integer empid FK "nullable REFERENCES users(id)"
        timestamptz timestamp "DEFAULT CURRENT_TIMESTAMP"
    }
```

### Notable PostgreSQL Features
- **Luhn-validated Account Numbers**: PostgreSQL functions `pseudo_encrypt`, `luhn`, and `check_luhn` generate unique account numbers from `id_seq` and enforce Luhn validity via a `CHECK` constraint.
- **Internal Bank Liquidity Account (`id = 0`)**: Deposits and withdrawals flow through internal account `id = 0`. A `BEFORE UPDATE` trigger (`reset_no_limit`) resets account `0`'s balance to `500000.00` so bank-side deposits/withdrawals remain balanced.
- **Closed Account Archival**: Closing an account requires a `$0.00` balance, transitions `standing` to `CLOSED`, and reassigns ownership away from the customer.
- **Role Distinction**: A shared `users` table distinguishes customers and employees via `level IN ('CUSTOMER', 'EMPLOYEE')`.

---

## MongoDB Database Design

MongoDB database: **`Banking-cluster`**

### Collections

#### 1. `AccountNotesBanking` (Account Notes)
Append-only employee notes attached to PostgreSQL accounts (and optionally a specific transaction).

```json
{
  "_id": { "$oid": "6750012a9c4b2e001f8a1234" },
  "accountId": 10,
  "employeeId": 2,
  "text": "Processed customer wire transfer after verifying photo ID in branch.",
  "tags": ["wire-transfer", "customer-request", "identity-verified"],
  "timestamp": { "$date": "2026-12-02T21:15:00.000Z" },
  "transactionID": 42
}
```

#### 2. `ActivityLogsBanking` (Employee Activity Logs)
Audit trail of significant employee actions.

```json
{
  "_id": { "$oid": "6750012b9c4b2e001f8a5678" },
  "employeeId": 2,
  "actionType": "WIRE_TRANSFER",
  "affectedId": 10,
  "timestamp": { "$date": "2026-12-02T21:15:00.000Z" },
  "details": "Wire transfer of $500.00 to 1295061489040838: Customer requested wire for rent."
}
```

#### 3. `TagCollection` (Known Tags Catalog)
Stores unique normalized tags for autocomplete/suggestion queries.

```json
{
  "_id": { "$oid": "6750012c9c4b2e001f8a9012" },
  "tag": "suspicious-activity"
}
```

### Indexes
- `TagCollection`: Unique ascending index on `tag` (created automatically by `TagDAO.insert()`).
- Recommended indexes on `AccountNotesBanking` & `ActivityLogsBanking` (run in `mongosh` on `Banking-cluster`):

```javascript
// Multikey index on tags for efficient tag filtering
db.AccountNotesBanking.createIndex({ tags: 1 });
// Account notes lookup sorted newest-first
db.AccountNotesBanking.createIndex({ accountId: 1, timestamp: -1 });
// Activity logs by affected account/user and employee
db.ActivityLogsBanking.createIndex({ affectedId: 1, timestamp: -1 });
db.ActivityLogsBanking.createIndex({ employeeId: 1, timestamp: -1 });
```

---

## Note Tag Format & Suggested Tags

Tags are the sole categorization mechanism on notes—each note carries an array of one or more string tags.

### Normalization Rules (`NoteService.normalizeTag` / `normalizeTags`)
Before any note is saved, every tag is automatically normalized:
1. Leading/trailing whitespace is trimmed.
2. Converted to lowercase.
3. Internal whitespace and underscores (`_`) are replaced with hyphens (`-`).
4. Non-alphanumeric characters (other than `-`) are stripped; consecutive/leading/trailing hyphens are collapsed/removed.
5. Blank tags are rejected, duplicate tags are removed (preserving order), and a note must have **at least one valid tag**.

Example: `"  Customer Request! "` + `"customer_request"` → `["customer-request"]`.

### Starter Suggested Tags
When writing notes or wire transfer explanations, the UI displays both existing in-use tags and starter suggestions from `NoteService.SUGGESTED_TAGS`:

| Tag | Typical Usage |
|---|---|
| `general` | General account note |
| `suspicious-activity` | Flags unusual activity (triggers `[FLAGGED]` until a newer `resolved` note is added) |
| `customer-request` | Action requested directly by the customer |
| `wire-transfer` | Auto-attached to employee wire transfer notes |
| `identity-verified` | Customer identity was verified |
| `fraud-review` | Account or transaction under fraud investigation |
| `account-frozen` | Auto-attached when an employee freezes an account |
| `account-unfrozen` | Auto-attached when an employee unfreezes an account |
| `large-deposit` | Unusually large incoming deposit |
| `large-withdrawal` | Unusually large withdrawal |
| `customer-contact` | Record of a call, visit, or message |
| `address-change` | Customer contact/address update |
| `complaint` | Customer-submitted complaint |
| `follow-up-required` | Signals another employee needs to follow up |
| `resolved` | Closes an earlier `suspicious-activity` flag when timestamped after the flag |

---

## Polyglot Persistence Rationale

- **Why PostgreSQL for users, accounts, and transactions?**
  Financial balances and money transfers demand strict schema enforcement, foreign-key referential integrity, `CHECK` constraints (Luhn account numbers, valid account types/standings), and ACID multi-row transactions so funds are never debited from one account without being credited to another.
- **Why MongoDB for account notes, tags, and activity logs?**
  Notes and audit entries are text-heavy, append-only, and carry multi-valued tag arrays (`tags: [...]`) that benefit from document storage, flexible optional metadata (like optional linked transaction IDs), and multikey array indexing without rigid join tables.

---

## Cross-Database References & Consistency Strategy

- **Cross-Database References**: MongoDB documents store the relational PostgreSQL integer primary keys (`accountId`, `employeeId`, `affectedId`, and optional `transactionID`, with `-1` when no transaction is linked). The UI resolves user/account display labels by matching those IDs against cached PostgreSQL records in `QueryCache`.
- **PostgreSQL-First System of Record**:
  For operations touching both databases (employee **wire transfers** and **freeze/unfreeze**):
  1. Input validation (including checking that the required note is non-blank and tags normalize to at least one valid tag) runs **before** any database write.
  2. The PostgreSQL balance transfer or account standing update executes **first** inside a JDBC transaction. If PostgreSQL fails, no MongoDB note or log is written.
  3. Once PostgreSQL commits, the MongoDB note and activity log are written. **A MongoDB failure never rolls back or alters a completed PostgreSQL banking operation.**
  4. If the MongoDB note write fails after PostgreSQL succeeded, the application displays a clear `"Partial Failure"` warning and automatically opens `NoteView` in **retry mode** (`Mode.RETRY_NOTE`) with the employee's note and tags pre-filled so they can retry saving the note without re-running the financial transaction. If an activity log write fails, the user is warned while preserving the completed operation.

---

## DAO Implementation

All DAOs implement the generic `DataAccessObject<T>` interface (`pack`, `getByID`, `getAll`, `insert`, `deleteByID`) plus entity-specific query methods:

- **PostgreSQL JDBC DAOs** (`UserDAO`, `AccountDAO`, `TransactionDAO`):
  - Obtain connections from a `javax.sql.DataSource` supplied by `DatabaseConfig` (with constructor injection overloads for unit testing).
  - Use `PreparedStatement` for all parameterized queries, `try-with-resources` for connections, and explicit `conn.setAutoCommit(false)` / `conn.commit()` for atomic multi-account updates (`AccountDAO.updateAccounts`).
- **MongoDB Driver DAOs** (`NoteDAO`, `LogDAO`, `TagDAO`):
  - Use `MongoClients.create(uri)` inside `try-with-resources` blocks targeting `Banking-cluster`.
  - Translate `MongoException` into safe application-level boolean/null return values logged via SLF4J so database outages do not crash the TUI.

---

## Configuration

Database credentials are loaded externally from a `.env` file via `dotenv-java` and excluded from Git via `.gitignore` (`*.env`).

Create `banking-app/.env` with your local/Atlas connection details (**never commit this file**):

```env
POSTGRES_HOST=localhost:5432
POSTGRES_USER=your_postgres_username
POSTGRES_PASSWORD=your_postgres_password
POSTGRES_DB=your_postgres_database

MONGOURL=mongodb+srv://your_mongo_user:your_mongo_password@your-cluster.mongodb.net/
```

> **Note on `MONGOURL`**: Do **not** include `<` or `>` angle brackets around your password, and URL-encode any special characters in the password.

---

## Creating & Seeding Employee Accounts

Self-registration in the UI always creates `CUSTOMER` accounts (enforced by the `users.level` column default). To seed an employee account:

1. Register a user through the **Register** tab in the app (this securely hashes the password with Spring Security's `PasswordEncoder`).
2. Promote that user to an employee in PostgreSQL:
   ```sql
   UPDATE users SET level = 'EMPLOYEE' WHERE username = 'your_employee_username';
   ```
3. Ensure the internal bank account (`id = 0`) exists for deposits/withdrawals:
   ```sql
   INSERT INTO users (id, username, password, fname, lname, level)
   VALUES (0, 'bank_system', 'disabled', 'Bank', 'System', 'EMPLOYEE')
   ON CONFLICT (id) DO NOTHING;

   INSERT INTO accounts (id, custid, type, standing, balance)
   VALUES (0, 0, 'CHECKING', 'GOOD', 500000.00)
   ON CONFLICT (id) DO NOTHING;
   ```

---

## Setup & Run Instructions

### Prerequisites
- **Java 21+**
- **Maven 3.9+**
- **PostgreSQL** instance (local or hosted)
- **MongoDB** instance (local or MongoDB Atlas)

### 1. Initialize PostgreSQL
Run the DDL statements in [`Scripts/Rev Bank Script.sql`](Scripts/Rev%20Bank%20Script.sql) in order (functions `luhn`, `check_luhn`, `pseudo_encrypt`, `reset_no_limit_balance`, sequence `id_seq`, tables `users`, `accounts`, `transactions`, and trigger `reset_no_limit` — **do not run the `DROP` lines**). Then seed the internal `id = 0` account and at least one employee account as shown above.

### 2. Configure `.env`
Create `banking-app/.env` as described in [Configuration](#configuration).

### 3. Build & Run

From the `banking-app/` directory:

```bash
cd banking-app
mvn compile exec:java
```

Or run in a dedicated forked JVM (recommended for clean JLine native terminal handling):

```bash
cd banking-app
mvn compile exec:exec -Dexec.executable=java -Dexec.args="-cp %classpath com.lmgbgpatr.Main"
```

---

## Keyboard Navigation

| Context | Key | Action |
|---|---|---|
| Global / Dialogs | `Tab` / `Shift+Tab` | Move focus between inputs and controls |
| Global / Dialogs | `Enter` | Submit form / confirm selection |
| Global / Dialogs | `Esc` | Close current dialog (log out from Dashboard, quit from Login) |
| Login / Account Creation | `F1` | Switch tabs (`Login` / `Register`, `Checking` / `Saving`) |
| Customer Profile | `F1` / `F2` | Save profile / Refresh profile |
| Employee Dashboard | `F1` | Cycle focus within the active widget (search → filters → tree) |
| Employee Dashboard | `F2` | Switch active dashboard pane (`Users` → `Notes Search` → `Activity Logs`) |
| Trees / Toggles | `Up` / `Down` | Move selection |
| Trees / Toggles | `Left` / `Right` / `Enter` | Expand/collapse nodes, toggle switches, or open menu actions |
| Service View | `F1` | Switch focus between `Account Manager` and `Actions` |
| Account View | `F1` / `F2` | Cycle focus across Options, Transactions, and (for employees) Account Notes |

---

## Running Tests

All unit tests (service layer + PostgreSQL/MongoDB DAO tests) mock their dependencies and run completely offline without live PostgreSQL or MongoDB instances:

```bash
cd banking-app
mvn test
```

Covered test suites:
- `AuthServiceTest` — login, registration validation, password encoding, profile updates, session delegation
- `AccountServiceTest` — Luhn validation, account opening, account closing, employee-only freeze/unfreeze
- `TransactionServiceTest` — amount bounds, overdraft prevention, frozen/closed rejection, atomic transfer ordering, employee `empid` attribution, deposit/withdrawal routing, partial-write failure behavior
- `QueryServiceTest` — employee vs. customer access control, counterparty account masking, internal-transfer deduplication, employee-only notes/logs
- `NoteServiceTest` & `LogServiceTest` — tag normalization, CSV parsing, deduplication, blank rejection, note and activity log creation
- `AccountDAOTest`, `TransactionDAOTest`, `UserDAOTest`, `LogDAOTest` — JDBC/MongoDB document packing and CRUD interactions

---

## Known Limitations

- **MongoDB DAO queries vs. in-memory filtering**: `NoteViewer` and `LogViewer` currently filter notes (by tag, author, date range) and logs (by employee, action type, account, date range) over `QueryCache` results loaded from `getAll()` rather than pushing `$in`/`$all`/date filters directly into MongoDB queries.
- **Wire transfer type label**: Employee wire transfers are stored in PostgreSQL with `type = 'TRANSFER'` and linked to the employee via `empid` (with full wire transfer notes and `WIRE_TRANSFER` activity logs in MongoDB).
- **Transaction history filtering**: Date/type filtering is implemented for notes and activity logs, while customer `TxViewer` groups transactions chronologically by date without an interactive filter bar.
- **MongoDB connection pooling**: `NoteDAO`, `LogDAO`, and `TagDAO` currently open a `MongoClient` per operation rather than sharing a single application-wide pooled `MongoClient`.

---

## Optional Enhancements Completed

- **Full-Screen Terminal UI (TUI)**: Built with TamboUI rather than plain `Scanner` prompts, featuring modal dialogs, scrollable trees, focus-aware highlighting, and a custom reusable `ToggleElement`.
- **Luhn-Validated Account Numbers**: PostgreSQL-generated pseudo-encrypted account numbers with both database `CHECK` validation and live color-coded UI validation in `TransferView`.
- **Client-Side Query Caching (`QueryCache`)**: Versioned cache with granular staleness invalidation across users, accounts, transactions, notes, and logs to keep the TUI responsive.
- **Live Tag Autocomplete Hints & Partial-Failure Recovery**: `NoteView` dynamically filters suggested/existing tags as you type and supports one-step note retry if MongoDB fails after a PostgreSQL write succeeds.
- **Rolling File Logging**: SLF4J + Logback writes structured runtime diagnostics to `logs/app.log` without corrupting the terminal UI.
