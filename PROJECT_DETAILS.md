# CashCompass — Personal Finance Management System
### Complete Project Report & Development Context

---

## 1. PROJECT OVERVIEW

**CashCompass** is a full-stack web application that helps individuals track their daily
expenses, set monthly category budgets, and get an intelligent prediction of whether
their current spending will let them "survive" the month within their income.

It is a mini project built with a modern full-stack architecture: a **Spring Boot REST API**
backend, a **React + Vite** frontend, **MySQL** database, and **JWT-based authentication**.

**Tagline:** *Track. Budget. Predict. Survive.*

---

## 2. PROBLEM STATEMENT

Most people record expenses in notes or memory and lose track of where their money goes.
They overspend without realizing it and run out of money before month-end. Existing apps
are either too complex or do not give a clear, simple answer to the question every
salaried person asks: *"Will my money last until the end of this month?"*

CashCompass solves this by:
- Recording expenses with category and date
- Comparing spending against budgets
- Using a **weighted daily-average algorithm** to predict if the user can survive the month
- Suggesting a **safe daily spending limit**

---

## 3. OBJECTIVES

1. Provide secure user registration and login (JWT-based).
2. Allow users to add, edit, delete, filter, and export expenses.
3. Let users set monthly budgets per category.
4. Show a dashboard with monthly comparisons and trends.
5. Visualize spending with charts (pie, bar, line).
6. **Predict** whether the user can survive the current month within their income.
7. Suggest a safe daily spending limit to stay within budget.

---

## 4. TECH STACK

| Layer            | Technology                                  |
|------------------|---------------------------------------------|
| Frontend         | React 18, Vite 5, Tailwind CSS 3, Recharts   |
| Routing          | React Router DOM 6                          |
| HTTP Client      | Axios (with JWT interceptor)                |
| Notifications    | react-hot-toast                             |
| Backend          | Spring Boot 3.2.0, Java 17                  |
| Security         | Spring Security, JWT (jjwt 0.11.5), BCrypt  |
| Data Access      | Spring Data JPA, Hibernate 6                |
| Database         | MySQL 8.0                                   |
| Build Tools      | Maven (backend), npm (frontend)             |
| Containerization | Docker Compose (optional)                   |

---

## 5. ARCHITECTURE

### High-Level Flow
```
Browser (React SPA)
    │  (Vite dev proxy /api → :8080)
    ▼
React Frontend (:5173)  ──HTTP + JWT──▶  Spring Boot REST API (:8080)
                                              │
                                              ├── Spring Security (JWT filter)
                                              ├── Controllers
                                              ├── Services (business logic)
                                              ├── Repositories (JPA)
                                              ▼
                                         MySQL 8.0 (:3306)
```

### Backend Layers (Spring Boot)
```
Controller (REST endpoints)
   │
   ▼
Service (business logic — prediction, dashboard, auth, expenses, budgets, profile)
   │
   ▼
Repository (Spring Data JPA interfaces — custom queries)
   │
   ▼
Entity (User, Expense, Budget — mapped to MySQL tables)
```

### Frontend Structure
```
frontend/src/
├── api/            → axios.js (JWT interceptor), expense.js, budget.js, dashboard.js, auth.js, prediction.js, profile.js
├── components/      → Layout, Sidebar, Topbar, ProtectedRoute, StatCard, etc.
├── context/         → AuthContext (login state, token), ThemeContext (dark mode)
├── pages/           → Login, Signup, Dashboard, Expenses, AddExpense, Budget, Analytics
├── App.jsx          → Routes (public + protected)
└── main.jsx         → Entry point
```

---

## 6. DATABASE SCHEMA

Three tables, auto-created by Hibernate (`ddl-auto=update`):

### `users`
| Column          | Type          | Notes                          |
|-----------------|---------------|--------------------------------|
| id              | BIGINT (PK)   | Auto-increment                 |
| name            | VARCHAR       | Not null                       |
| email           | VARCHAR (UQ)  | Unique, validated              |
| password        | VARCHAR       | BCrypt hash                    |
| role            | VARCHAR       | Default "USER"                 |
| monthly_income  | DECIMAL(10,2) | Used by prediction engine      |
| created_at      | DATETIME      | Auto                           |

### `expenses`
| Column       | Type          | Notes                          |
|--------------|---------------|--------------------------------|
| id           | BIGINT (PK)   | Auto-increment                 |
| amount       | DECIMAL(10,2) | Positive only                  |
| category     | VARCHAR       | e.g. Food, Transport, Bills    |
| date         | DATE          | When expense occurred          |
| description   | VARCHAR(500)  | Optional note                  |
| created_at   | DATETIME      | Auto                           |
| user_id      | BIGINT (FK)   | → users.id                     |

### `budgets`
| Column        | Type          | Notes                                    |
|---------------|---------------|------------------------------------------|
| id            | BIGINT (PK)   | Auto-increment                           |
| category      | VARCHAR       | Budget category                          |
| limit_amount  | DECIMAL(10,2) | Monthly limit                            |
| month         | VARCHAR(7)    | Format "YYYY-MM"                         |
| created_at    | DATETIME      | Auto                                     |
| user_id       | BIGINT (FK)   | → users.id                               |

Unique constraint: `(category, month, user_id)` — one budget per category per month per user.

### Entity Relationships
```
User (1) ──── (N) Expense     (a user has many expenses)
User (1) ──── (N) Budget      (a user has many budgets)
```

---

## 7. REST API ENDPOINTS

### Authentication (`/api/auth` — public, no token needed)
| Method | Endpoint              | Description                    |
|--------|-----------------------|--------------------------------|
| POST   | /api/auth/register    | Register new user → JWT        |
| POST   | /api/auth/login        | Login → JWT                    |

### Expenses (`/api/expenses` — JWT required)
| Method | Endpoint               | Description                          |
|--------|------------------------|--------------------------------------|
| GET    | /api/expenses          | List (paginated, filter by category, search, date range) |
| POST   | /api/expenses          | Create expense                      |
| PUT    | /api/expenses/{id}     | Update expense                       |
| DELETE | /api/expenses/{id}     | Delete expense                       |
| GET    | /api/expenses/export   | Download all expenses as CSV         |

### Budgets (`/api/budgets` — JWT required)
| Method | Endpoint        | Description                              |
|--------|-----------------|------------------------------------------|
| GET    | /api/budgets    | List budgets (optional ?month=YYYY-MM)   |
| POST   | /api/budgets    | Create or update a budget                |

### Dashboard (`/api/dashboard` — JWT required)
| Method | Endpoint                | Description                            |
|--------|-------------------------|----------------------------------------|
| GET    | /api/dashboard/summary  | Totals (this/last month, all-time), category breakdown, 6-month trend |

### Prediction (`/api/prediction` — JWT required)
| Method | Endpoint           | Description                                     |
|--------|--------------------|-------------------------------------------------|
| GET    | /api/prediction    | Predict if user can survive the month + advice  |

### Profile (`/api/profile` — JWT required)
| Method | Endpoint               | Description                              |
|--------|------------------------|------------------------------------------|
| GET    | /api/profile          | Get income, spent, remaining            |
| PUT    | /api/profile/income   | Set monthly income                       |

---

## 8. CORE ALGORITHM — SPENDING PREDICTION ENGINE

This is the standout feature of the project, implemented in `PredictionService.java`.

### Inputs
- User's `monthly_income` (from profile)
- All expenses in the **current month** (from DB)

### Steps
```
1. remaining         = monthlyIncome − spentThisMonth
2. daysElapsed      = days from month start to today
3. daysLeftInMonth  = days from today to month-end
4. Build daily spend array for elapsed days this month

5. WEIGHTED daily average:
   weight(i) = i + 1   (most recent day gets highest weight)
   weightedAvg = Σ(daily[i] × weight[i]) / Σ(weight[i])
   → Recent spending influences prediction more than old spending.

6. Trend detection (needs ≥ 4 elapsed days):
   Compare first-half spend vs second-half spend:
   - change > +10% → INCREASING
   - change < -10% → DECREASING
   - otherwise     → STABLE

7. Projected month-end total:
   projectedTotal = spentThisMonth + (weightedAvg × daysLeftInMonth)

8. Can survive month?
   canSurvive = projectedTotal <= monthlyIncome

9. Safe daily spending limit:
   safeDaily = remaining / daysLeftInMonth

10. Days left (CAPPED at month-end, never beyond):
    rawDaysLeft = remaining / weightedAvg
    daysLeft = min(rawDaysLeft, daysLeftInMonth)

11. Build a plain-English message:
    ✅ "You can survive this month! ... To last the full month, keep daily spending under $X."
    🚨 "At current spending, your balance runs out N days before month-end (date)."
    + trend note (⚠️ up X% / 📉 down X%)
```

### Why weighted average?
A simple average treats day 1 and day 30 equally, so a cheap week early in the month
hides an expensive recent trend. Weighting recent days higher makes the prediction
react quickly to the user's *current* spending pace — which is what determines whether
they survive the month.

---

## 9. FEATURE MODULES

### 9.1 Authentication Module
- Register with name, email, password (BCrypt hashed)
- Login returns a JWT token (valid 24 hours)
- Token stored in localStorage; attached to every request by Axios interceptor
- Protected routes redirect to /login if no/invalid token
- 401 handling auto-logs-out the user

### 9.2 Expense Module
- Add expense: amount, category, date, description
- Edit / delete expenses
- List with pagination (10 per page)
- Filter by category, search by description, filter by date range
- Export all expenses to CSV

### 9.3 Budget Module
- Set a monthly spending limit per category
- One budget per category per month (unique constraint)
- POST creates or updates (upsert)

### 9.4 Dashboard Module
- Summary cards: total this month, total last month, all-time total, expense count
- Category breakdown (all-time) → pie chart data
- 6-month spending trend (with budget overlay)

### 9.5 Analytics Module (frontend)
- Pie chart: spending by category
- Bar chart: category comparison
- Line chart: monthly spending trend (last 6 months)
- Category summary table with % of total

### 9.6 Prediction Module
- The survival-prediction engine described in Section 8
- Auto-calculates remaining balance from income − spent
- Shows: balance, avg daily spend, safe daily limit, days left, projected month total, trend, plain-English advice

### 9.7 Profile Module
- View income, spent this month, remaining
- Set/update monthly income (feeds the prediction engine)

### 9.8 UI/UX
- Responsive layout with collapsible sidebar
- Dark mode support (ThemeContext)
- Toast notifications (react-hot-toast)
- Loading spinners
- Form validation (frontend + backend)

---

## 10. SECURITY IMPLEMENTATION

- **Password storage:** BCrypt (one-way hash, salted). Cannot be reversed.
- **Authentication:** JWT (HS256), 24-hour expiry, sent as `Authorization: Bearer <token>`.
- **Authorization:** `JwtAuthFilter` validates token on every protected request and
  loads the user via `UserDetailsServiceImpl`.
- **Endpoint protection:** `/api/auth/**` is public; everything else requires a valid JWT.
- **CORS:** Configured to allow the frontend origin (http://localhost:5173).
- **Stateless:** `SessionCreationPolicy.STATELESS` — no server-side sessions.
- **Input validation:** Bean Validation (`@Valid`, `@NotBlank`, `@Positive`, `@Email`).
- **Global exception handling:** `GlobalExceptionHandler` returns clean JSON errors.

---

## 11. HOW TO RUN

### Prerequisites
| Tool   | Version |
|--------|---------|
| Java   | 17+     |
| Maven  | 3.8+    |
| Node.js| 18+     |
| MySQL  | 8.0     |

### Quick start (one click)
Double-click `start.bat` in `C:\Project_CashCompass`.

### Manual start
```
1. Start MySQL:        net start MySQL80
2. Start backend:      cd backend && mvn spring-boot:run   (→ :8080)
3. Start frontend:     cd frontend && npm run dev          (→ :5173)
4. Open browser:       http://localhost:5173
```

### Database credentials
```
Host: localhost:3306 | DB: CashCompass | User: root | Pass: Admin@12345
```

---

## 12. PROJECT STRUCTURE (FILE TREE)

```
C:\Project_CashCompass\
├── start.bat / stop.bat          ← one-click run/stop
├── docker-compose.yml            ← optional container setup
├── README.md
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/CashCompass/
│       ├── CashCompassApplication.java        ← entry point
│       ├── config/SecurityConfig.java        ← security + CORS
│       ├── controller/                       ← REST endpoints (6 files)
│       ├── dto/                              ← request/response objects (12 files)
│       ├── entity/                           ← User, Expense, Budget
│       ├── exception/                        ← global error handling
│       ├── repository/                       ← JPA interfaces + custom queries
│       ├── security/                         ← JwtUtils, JwtAuthFilter, UserDetailsService
│       └── service/                           ← business logic (6 services)
│   └── src/main/resources/application.properties
└── frontend/
    ├── package.json
    ├── vite.config.js                        ← proxy /api → :8080
    └── src/
        ├── App.jsx / main.jsx / index.css
        ├── api/                               ← axios + API helpers
        ├── components/                        ← Layout, Sidebar, etc.
        ├── context/                           ← AuthContext, ThemeContext
        └── pages/                             ← 7 pages
```

---

## 13. TESTING / DEMO DATA

Sample accounts (passwords recovered via BCrypt guess-verification):
| Email              | Password |
|--------------------|----------|
| mukesh@gmail.com   | 123456   |
| sasi@gmail.com     | 123456   |
| abhijith@gmail.com | 123456   |
| dharshan@gmail.com | 123456   |

To view the database:
- **GUI:** MySQL Workbench → connect root / Admin@12345 → Schemas → CashCompass → Tables
- **CLI:** `"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -pAdmin@12345 CashCompass`

---

## 14. PROPOSED FUTURE ENHANCEMENTS
*(Ideas to continue developing — see Section 15 for build prompts)*

1. **Recurring expenses** — auto-add rent/salary/subscription on a schedule.
2. **Income tracking** — record multiple income sources, not just one monthly figure.
3. **Savings goals** — set a target (e.g. "Save ₹20,000 for a trip") and track progress.
4. **Multi-currency support** — let users pick ₹, $, €, £.
5. **Email/SMS alerts** — notify when a budget exceeds 80% or when predicted to run out.
6. **Expense categories management** — let users create custom categories + icons.
7. **Data import** — import expenses from CSV / bank statement.
8. **Monthly reports** — generate a PDF summary at month-end.
9. **Role-based admin panel** — ADMIN role can see aggregate stats across all users.
10. **Password reset via email** — forgot-password flow with token link.
11. **Mobile-responsive PWA** — installable on phone, offline support.
12. **AI insights** — "You spent 30% more on food this month vs last month" tips.
13. **Data export to Excel/PDF** — beyond current CSV.
14. **Group/shared budgets** — families or roommates share a budget.

---

## 15. AI PROMPT TO CONTINUE BUILDING (copy-paste ready)

> Use the prompt below in a new AI chat (or continue here) to keep developing CashCompass.
> It gives the AI full context of the existing project so it can add features cleanly.

```
I am building "CashCompass", a personal finance management web app (my mini/academic project).
I want to add new features and continue developing it. Here is the full context of the
existing project so you understand the codebase before making changes.

TECH STACK
- Frontend: React 18 + Vite 5 + Tailwind CSS 3 + Recharts + React Router 6 + Axios + react-hot-toast
- Backend: Spring Boot 3.2.0 (Java 17) + Spring Security + JWT (jjwt) + Spring Data JPA / Hibernate 6
- Database: MySQL 8.0 (schema name: CashCompass)
- Auth: JWT bearer token (24h expiry), BCrypt password hashing, stateless sessions

EXISTING ARCHITECTURE
- Backend layers: Controller → Service → Repository (JPA) → Entity
- Frontend: api/ (axios + JWT interceptor), components/, context/ (AuthContext, ThemeContext), pages/
- Vite dev server proxies /api → http://localhost:8080
- Spring Security permits /api/auth/** publicly; all other endpoints require a valid JWT
- JWT filter (JwtAuthFilter) validates token and loads user via UserDetailsServiceImpl
- GlobalExceptionHandler returns clean JSON errors

EXISTING ENTITIES
- User: id, name, email, password(BCrypt), role(default USER), monthlyIncome(BigDecimal), createdAt
- Expense: id, amount(BigDecimal), category, date(LocalDate), description, createdAt, user(ManyToOne)
- Budget: id, category, limitAmount(BigDecimal), month("YYYY-MM"), createdAt, user(ManyToOne)
  unique constraint: (category, month, user_id)

EXISTING ENDPOINTS
- POST /api/auth/register, POST /api/auth/login
- GET/POST/PUT/DELETE /api/expenses (paginated, filter by category/search/date-range), GET /api/expenses/export (CSV)
- GET/POST /api/budgets (upsert per category+month)
- GET /api/dashboard/summary (totals, category breakdown, 6-month trend)
- GET /api/prediction (weighted daily-average survival prediction for current month)
- GET /api/profile, PUT /api/profile/income

EXISTING FRONTEND PAGES
- Login, Signup (public)
- Dashboard, Expenses (list+filters+CSV), AddExpense (add/edit), Budgets, Analytics (pie/bar/line charts)

EXISTING KEY ALGORITHM
PredictionService uses a weighted daily average (recent days weighted higher) of the current
month's spending to project month-end total, decide if the user can "survive" the month within
their income, and suggest a safe daily spending limit. Trend = first-half vs second-half spend.

CONFIG
- application.properties: MySQL root / Admin@12345, jwt.secret, cors.allowed-origins=http://localhost:5173
- ddl-auto=update (Hibernate auto-creates/updates tables)

CONVENTIONS TO FOLLOW
- Keep the layered structure: new entity → repository → service → controller → DTO
- New frontend features: add api helper in src/api, page in src/pages, route in App.jsx, nav item in Sidebar.jsx
- Use Tailwind utility classes consistent with existing pages (card, btn-primary classes)
- Validate input with Bean Validation on DTOs (@NotBlank, @Positive, etc.)
- Return clean JSON; add error cases to GlobalExceptionHandler if needed
- Keep everything per-user (resolve current user from SecurityContextHolder, like existing services)

NOW, I want to add the following feature(s). Please implement them following the conventions above,
giving me the exact files to create/modify with full code, and the steps to test:
[FILL IN YOUR CHOSEN FEATURE(S) FROM THE FUTURE ENHANCEMENTS LIST HERE — e.g. "Recurring expenses" or "Savings goals"]

Please implement one feature at a time, fully, with backend + frontend code and test instructions.
```

---

## 16. SUMMARY FOR THE REPORTER (quick talking points)

- **What it is:** A full-stack personal finance tracker with expense logging, budgets, analytics, and a spending-survival prediction engine.
- **Stack:** React + Spring Boot + MySQL + JWT.
- **Innovation:** The prediction engine uses a *weighted daily average* (not a flat average) so it adapts to recent spending, compares against monthly income, and tells the user in plain language whether they will run out of money before month-end and what their safe daily spending limit is.
- **Security:** BCrypt password hashing, JWT auth, stateless backend, CORS — production-style security practices.
- **Scope for extension:** 14 future enhancements identified (recurring expenses, savings goals, alerts, reports, etc.).

---

## 17. NEW FEATURES ADDED (v2)

The following four features were added on top of the original core.

### 17.1 Savings Goals (`/api/goals`)
- Set a target (title, target amount, optional target date, notes) and track progress.
- Add money to or withdraw from a goal; each move is logged as a contribution (history kept).
- Over-withdraw is blocked (cannot withdraw more than saved).
- Auto-computed: saved amount, remaining, progress %, days remaining, completed flag.
- **Entities:** `Goal`, `GoalContribution` → tables `goals`, `goal_contributions`.
- **Endpoints:** CRUD `/api/goals`, plus `POST /api/goals/{id}/contributions` and `GET /api/goals/{id}/contributions`.

### 17.2 Monthly PDF Reports (`/api/reports/monthly?month=YYYY-MM`)
- Generates a downloadable PDF for any month using OpenPDF (free, LGPL).
- Sections: Summary (total spent, budget, vs-budget, month-over-month), Spending by Category (with within/over status), Top 5 Expenses, Savings Goals snapshot.
- **Library added:** `com.github.librepdf:openpdf`.

### 17.3 CSV Data Import (`/api/expenses/import`)
- Upload a CSV (CashCompass format or a bank statement), auto-detect columns, then map each CSV column to Amount / Category / Date / Description.
- Frontend parses with PapaParse and shows a preview before importing.
- Backend flexibly parses amounts (currency symbols `$/₹`, thousands commas, `(parentheses)` for negatives) and 7 date formats; rejects invalid rows and reports per-row reasons.
- **Library added:** `papaparse` (frontend).

### 17.4 Group / Shared Budgets (`/api/groups`)
- A user creates a group (becomes OWNER) and invites registered users by email.
- Invitation lifecycle: `PENDING → ACCEPTED / DECLINED` (invitee accepts or declines).
- Shared **budgets** (per category + month) and shared **expenses** (any member logs; paid-by tracked) — combined spending counts toward shared budgets.
- Permission model: only the OWNER can delete the group or remove members; non-members get 404 (group existence is not leaked); members can add expenses and budgets.
- **Entities:** `Group` (table `user_groups` — "groups" is reserved in MySQL 8), `GroupMember`, `GroupExpense`, `GroupBudget`.

### 17.5 Rule-based Finance Assistant (`/api/chat`)
- A chatbot that answers questions about the user's own finances, using **rule-based intent detection** (no external AI API — data stays in the app).
- Detects intent from keywords and fetches real data via the existing services:
  - Total spent this/last month; spending by category
  - Top categories (all-time breakdown) and biggest expense of the month
  - Budget status (per category or overall, flags over-budget)
  - Savings goals (list, or a specific goal by name)
  - Remaining balance (income − spent)
  - **"Can I survive this month?"** reuses the weighted-daily-average prediction engine
- Replies in plain English; returns tappable follow-up suggestions.
- **Frontend:** floating chat widget (bottom-right bubble) available on every page, with message history and quick replies.
- **Note for the report:** designed so the `ChatService` can be swapped to an LLM later if an API key is obtained — no frontend changes needed.

### 17.6 Auto-categorization on import (`/api/category-rules`)
- Since there is **no Google Pay / bank API** to pull a user's transactions automatically (all such APIs are merchant-side only, and a phone number is not an access credential), the realistic "automatic collection" path is: the user **exports** their GPay/bank statement CSV and imports it — which the existing Import feature already handles.
- To complete the flow ("add it to a particular category"), transactions are **auto-categorized from their description** using per-user keyword rules. When an imported row has no category, CashCompass matches the description against the user's rules (ordered by priority) — e.g. `swiggy` → FOOD, `bses` → BILLS, `amazon` → SHOPPING. Unmatched rows fall back to `OTHERS`.
- Rules are seeded with sensible defaults the first time a user needs them, and are fully editable (add/edit/delete, priority) on the **Category Rules** page.
- **Entities:** `CategoryRule` (keyword, category, priority, user) → table `category_rules`.
- **Endpoints:** CRUD `/api/category-rules`; integrated into `ImportService` (returns `autoCategorized` / `uncategorized` counts).

### Run the new features
Open http://localhost:5173, log in (e.g. `mukesh@gmail.com` / `123456`), and use the sidebar:
**Goals · Reports · Import · Groups**.

---

*End of document. Generated for the CashCompass mini project.*
