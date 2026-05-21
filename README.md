# SpendWise - Personal Finance Management App

---

## ⚡ ONE COMMAND TO RUN EVERYTHING

Open **Command Prompt** or **PowerShell** and run:

```
cd C:\Project_spendwise && start.bat
```

Or just **double-click** `start.bat` in `C:\Project_spendwise` — browser opens automatically.

---

## ▶️ HOW TO RUN (Easiest Way)

### One-Click Start
1. Go to `C:\Project_spendwise`
2. Double-click **`start.bat`**
3. Done — browser opens automatically at http://localhost:5173

### One-Click Stop
- Double-click **`stop.bat`** to stop everything

---

## 🖥️ Manual Step-by-Step (if you prefer terminal)

### Step 1 — Start MySQL
Open **Services** (press `Win + R` → type `services.msc` → Enter)
Find **MySQL80** → Right-click → **Start**

OR open Command Prompt as Administrator and run:
```
net start MySQL80
```

---

### Step 2 — Start Backend (Spring Boot)
Open a **new terminal** window and run:
```
cd C:\Project_spendwise\backend
mvn spring-boot:run
```
Wait until you see:
```
Started SpendWiseApplication in X seconds
```
Backend is ready at → http://localhost:8080

---

### Step 3 — Start Frontend (React)
Open **another new terminal** window and run:
```
cd C:\Project_spendwise\frontend
npm run dev
```
Wait until you see:
```
VITE ready in X ms
➜ Local: http://localhost:5173/
```
Frontend is ready at → http://localhost:5173

---

### Step 4 — Open Browser
Go to → **http://localhost:5173**
You will see the Login page.

---

## 🛑 How to Stop

**Stop Frontend** — go to the frontend terminal → press `Ctrl + C`

**Stop Backend** — go to the backend terminal → press `Ctrl + C`

**Stop MySQL** (optional):
```
net stop MySQL80
```

---

## ⚙️ Requirements (must be installed)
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
Database : spendwise
Username : root
Password : Admin@12345
```

---

## 🌐 App URLs
| Service | URL |
|---------|-----|
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080 |

---

## 📁 Project Structure
```
C:\Project_spendwise\
├── start.bat          ← Double-click to start everything
├── stop.bat           ← Double-click to stop everything
├── backend\           ← Spring Boot API (Java)
├── frontend\          ← React + Vite UI
└── docker-compose.yml ← Docker setup (optional)
```
