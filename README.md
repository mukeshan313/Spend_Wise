# 💰 CashCompass — Predictive Personal Finance & Budget Management System

Track expenses, set budgets, get an AI-style spending-survival prediction, manage savings goals, generate PDF reports, import bank statements, and share budgets with family or roommates — all in one place.

---

## ✨ Features

### Core
- **Authentication** — register & login with JWT, BCrypt password hashing
- **Expenses** — add, edit, delete, filter by category/search/date range, paginate, **export to CSV**
- **Budgets** — set a monthly spending limit per category; see spent vs limit with over-budget alerts
- **Dashboard** — monthly totals, all-time total, 6-month trend chart, category breakdown
- **Analytics** — pie / bar / line charts (spending by category, monthly trend)
- **Prediction engine** — a *weighted daily-average* algorithm predicts whether you'll survive the month within your income, and suggests a safe daily spending limit

### New features (added on top of the core)
- **🎯 Savings Goals** — set a target (e.g. "Save ₹20,000 for a trip"), add/withdraw money, track progress % and days remaining, with full contribution history
- **📄 Monthly Reports** — generate a **PDF** for any month with summary, category breakdown, top expenses, and savings-goal snapshot
- **📥 CSV Import** — upload a CSV (CashCompass format **or a bank statement**), auto-detect columns, map them to Amount/Category/Date/Description, preview, then import. Flexible parsing of currency symbols, commas, parentheses, and 7 date formats
- **🏷️ Auto-categorization** — when an imported row has no category, CashCompass reads the description and assigns a category (e.g. "Swiggy" → FOOD) using editable keyword rules; unmatched rows fall back to OTHERS
- **👥 Group / Shared Budgets** — create a group, invite members by email with an accept/decline invitation flow, share budgets and expenses; combined spending counts toward shared budgets. Owner-only controls
- **🤖 Finance Assistant** — a rule-based **chatbot** (floating widget) that answers questions about your spending, budgets, goals, balance, and survival prediction from real data — no external API needed

---

## ⚡ ONE COMMAND TO RUN EVERYTHING

Open **Command Prompt** or **PowerShell** and run:

```
cd C:\Project_CashCompass && start.bat
```

Or just **double-click** `start.bat` in `C:\Project_CashCompass` — browser opens automatically.

### One-Click Stop
- Double-click **`stop.bat`** to stop everything

---

## 🖥️ Manual Step-by-Step (if you prefer the terminal)

### Step 1 — Start MySQL
Open **Services** (`Win + R` → `services.msc` → Enter) → find **MySQL80** → right-click → **Start**.

Or in an admin Command Prompt:
```
net start MySQL80
```

### Step 2 — Start the Backend (Spring Boot)
Open a **new terminal** and run:
```
cd C:\Project_CashCompass\backend
mvn spring-boot:run
```
Wait until you see `Started CashCompassApplication in X seconds`. Backend runs at → http://localhost:8080

### Step 3 — Start the Frontend (React)
Open **another new terminal** and run:
```
cd C:\Project_CashCompass\frontend
npm run dev
```
Wait until you see `Local: http://localhost:5173/`. Frontend runs at → http://localhost:5173

### Step 4 — Open the Browser
Go to **http://localhost:5173** → you'll see the Login page.

> The order matters: **MySQL → Backend → Frontend → Browser**. The backend needs MySQL, and the frontend calls the backend.

### 🛑 How to Stop
- Frontend: `Ctrl + C` in the frontend terminal
- Backend: `Ctrl + C` in the backend terminal
- MySQL (optional): `net stop MySQL80`

---

## ⚙️ Requirements

| Tool | Version | Check command |
|------|---------|---------------|
| Java | 17+ | `java --version` |
| Maven | 3.8+ | `mvn --version` |
| Node.js | 18+ | `node --version` |
| MySQL | 8.0 | Check Services |

---

## 🔑 Database Credentials

```
Host     : localhost:3306
Database : CashCompass  (auto-created on first run)
Username : root
Password : Admin@12345
```

Tables (auto-created by Hibernate `ddl-auto=update`):
`users`, `expenses`, `budgets`, `goals`, `goal_contributions`, `user_groups`, `group_members`, `group_expenses`, `group_budgets`

> Note: the groups table is named `user_groups` because `groups` is a reserved word in MySQL 8.

---

## 🌐 App URLs & Pages

| Page | URL | Description |
|------|-----|-------------|
| Login | /login | JWT login |
| Signup | /signup | Register a new user |
| Dashboard | /dashboard | Monthly summary + trend + breakdown |
| Expenses | /expenses | List, filter, search, CSV export |
| Add/Edit Expense | /expenses/add, /expenses/edit/:id | Create or edit an expense |
| Budgets | /budgets | Monthly category budget limits |
| Analytics | /analytics | Charts & insights |
| **Goals** | /goals | 🆕 Savings goals & contributions |
| **Reports** | /reports | 🆕 Download a monthly PDF |
| **Import** | /import | 🆕 Upload a CSV & map columns |
| **Category Rules** | /category-rules | 🆕 Manage auto-categorization keyword rules |
| **Groups** | /groups | 🆕 Shared groups list |
| **Group detail** | /groups/:id | 🆕 Members, shared budgets & expenses |

A **floating chat assistant** (🤖) appears on every page (bottom-right).

| Service | URL |
|---------|-----|
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080 |

---

## 🔌 REST API Endpoints

> All endpoints except `/api/auth/**` require a `Authorization: Bearer <JWT>` header.

### Auth (`/api/auth`) — public
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/auth/register | Register → returns JWT |
| POST | /api/auth/login | Login → returns JWT |

### Expenses (`/api/expenses`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/expenses | List (paginated; filter by category/search/date range) |
| POST | /api/expenses | Create expense |
| PUT | /api/expenses/{id} | Update expense |
| DELETE | /api/expenses/{id} | Delete expense |
| GET | /api/expenses/export | Download CSV |
| POST | /api/expenses/import | 🆕 Bulk import expense rows (auto-categorizes from description) |

### 🆕 Category Rules (`/api/category-rules`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/category-rules | List rules (seeds defaults first time) |
| POST | /api/category-rules | Add a keyword → category rule |
| PUT | /api/category-rules/{id} | Update a rule |
| DELETE | /api/category-rules/{id} | Delete a rule |

### Budgets (`/api/budgets`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/budgets?month=YYYY-MM | List budgets for a month |
| POST | /api/budgets | Create or update a budget |

### Dashboard & Prediction
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/dashboard/summary | Totals, breakdown, 6-month trend |
| GET | /api/prediction | Survive-the-month prediction + advice |

### Profile (`/api/profile`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/profile | Income, spent, remaining |
| PUT | /api/profile/income | Set monthly income |

### 🆕 Savings Goals (`/api/goals`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/goals | List goals |
| POST | /api/goals | Create goal |
| GET / PUT / DELETE | /api/goals/{id} | Get / update / delete a goal |
| POST | /api/goals/{id}/contributions | Add or withdraw money |
| GET | /api/goals/{id}/contributions | Contribution history |

### 🆕 Reports (`/api/reports`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/reports/monthly?month=YYYY-MM | Download a monthly PDF |

### 🆕 Groups (`/api/groups`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/groups | My groups |
| POST | /api/groups | Create a group (you become owner) |
| GET | /api/groups/{id} | Group detail + members |
| DELETE | /api/groups/{id} | Delete group (owner only) |
| POST | /api/groups/{id}/invite | Invite a user by email |
| POST | /api/groups/{id}/accept | Accept my invitation |
| POST | /api/groups/{id}/decline | Decline my invitation |
| DELETE | /api/groups/{id}/members/{memberId} | Remove a member (owner only) |
| GET /api/groups/invites/pending | | My pending invitations |

### 🆕 Shared Expenses & Budgets (`/api/groups/{id}/...`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/groups/{id}/expenses | List shared expenses |
| POST | /api/groups/{id}/expenses | Add a shared expense |
| DELETE | /api/groups/{id}/expenses/{expId} | Delete (payer or owner) |
| GET | /api/groups/{id}/budgets?month=YYYY-MM | Shared budgets with spent/remaining |
| POST | /api/groups/{id}/budgets | Set or update a shared budget |

### 🆕 Chatbot (`/api/chat`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/chat | Ask a question about your finances |

Example questions the bot understands: *"How much did I spend this month?"*, *"How much on food?"*, *"Can I survive this month?"*, *"What are my top categories?"*, *"Show my goals"*, *"Am I over budget?"*, *"What's my balance?"*.

---

## 🧱 Tech Stack

| Layer | Technology |
|-------|-----------|
| Frontend | React 18, Vite 5, Tailwind CSS 3, Recharts, React Router 6, Axios, react-hot-toast, **PapaParse** (CSV) |
| Backend | Spring Boot 3.2.0 (Java 17), Spring Security, JWT, Spring Data JPA / Hibernate 6 |
| Database | MySQL 8.0 |
| PDF | **OpenPDF** (free, LGPL) |
| Auth | JWT (24h) + BCrypt, stateless |
| Containerization | Docker Compose (optional) |

---

## 📁 Project Structure

```
C:\Project_CashCompass\
├── start.bat / stop.bat          ← one-click run/stop
├── docker-compose.yml            ← optional container setup
├── README.md
├── PROJECT_DETAILS.md            ← full project report (for the reviewer)
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/CashCompass/
│       ├── CashCompassApplication.java
│       ├── config/                ← SecurityConfig (JWT + CORS)
│       ├── controller/            ← Auth, Expense, Budget, Dashboard,
│       │                            Prediction, Profile, Goal, Report,
│       │                            Import, Chat, Group, GroupExpense,
│       │                            GroupBudget controllers
│       ├── dto/                   ← request/response objects
│       ├── entity/                ← User, Expense, Budget, Goal,
│       │                            GoalContribution, Group, GroupMember,
│       │                            GroupExpense, GroupBudget
│       ├── exception/             ← global error handling
│       ├── repository/            ← JPA interfaces + custom queries
│       ├── security/              ← JwtUtils, JwtAuthFilter, UserDetailsService
│       └── service/               ← Auth, Expense, Budget, Dashboard,
│                                    Prediction, Profile, Goal, Report,
│                                    Import, Chat, Group, GroupExpense,
│                                    GroupBudget services
│   └── src/main/resources/application.properties
└── frontend/
    ├── package.json
    ├── vite.config.js             ← proxy /api → :8080
    └── src/
        ├── App.jsx / main.jsx / index.css
        ├── api/                    ← axios + API helpers (expenses, budgets,
        │                             goals, reports, groups, chat, …)
        ├── components/             ← Layout, Sidebar, Navbar,
        │                             ChatWidget, ProtectedRoute, …
        ├── context/                ← AuthContext, ThemeContext
        └── pages/                  ← Login, Signup, Dashboard, Expenses,
                                      AddExpense, Budget, Analytics, Goals,
                                      Reports, Import, Groups, GroupDetail
```

---

## 🗄️ Database Schema (overview)

- **users** — id, name, email, password (BCrypt), role, monthly_income, created_at
- **expenses** — id, amount, category, date, description, user_id
- **budgets** — id, category, limit_amount, month, user_id (unique: category+month+user)
- **goals** — id, title, target_amount, saved_amount, target_date, notes, completed, user_id
- **goal_contributions** — id, amount, type (ADD/WITHDRAW), note, goal_id
- **user_groups** — id, name, created_by
- **group_members** — id, group_id, user_id, role (OWNER/MEMBER), status (PENDING/ACCEPTED/DECLINED)
- **group_expenses** — id, amount, category, date, description, paid_by, group_id
- **group_budgets** — id, category, limit_amount, month, group_id (unique: category+month+group)

Relationships: a User has many Expenses, Budgets, Goals, and GroupMemberships; a Group has many Members, Expenses, and Budgets.

---

## 🔐 Security

- **Passwords:** BCrypt (one-way hash, never stored in plain text, cannot be reversed)
- **Auth:** JWT bearer tokens (HS256), 24-hour expiry, stateless sessions
- **Authorization:** `/api/auth/**` is public; every other endpoint requires a valid JWT
- **CORS:** configured for the frontend origin (http://localhost:5173)
- **Input validation:** Bean Validation on DTOs; per-user data isolation (every query is scoped to the authenticated user)
- **Groups:** non-members get 404 (group existence is not leaked); only the owner can delete the group or remove members

---

## 🧪 Try It

1. Open http://localhost:5173
2. Log in (or sign up a new account)
3. Set your monthly income (Profile) so the prediction engine works
4. Add a few expenses, set a budget, create a savings goal
5. Click the **chat bubble** (bottom-right) and ask: *"Can I survive this month?"*
6. Generate a **PDF report** from the Reports page
7. Create a **group**, invite another registered user by email, and share a budget
