# 🔗 DevSync — Collaborative Developer Assistant

DevSync is a team collaboration tool built for developers. It helps development teams **track tasks, monitor Git activity, manage groups, and predict merge conflicts** — all from a single dashboard inside VS Code.

---

## 📖 Table of Contents

- [What is DevSync?](#what-is-devsync)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Getting Started](#getting-started)
- [API Overview](#api-overview)
- [Project Structure](#project-structure)
- [Running the App](#running-the-app)

---

## 💡 What is DevSync?

DevSync is designed for **small to mid-size development teams** who want to stay in sync without leaving their code editor. Instead of jumping between Jira, Slack, and GitHub, DevSync brings everything into one place:

- See who is working on what ✅
- Catch merge conflicts *before* they happen 🔴
- Assign and track tasks in a Kanban-style board 📋
- Invite teammates with a simple link 🔗

---

## ✨ Features

### 👤 1. User Authentication
- **Register** a new account — choose your role (Team Lead or Developer)
- **Login** with email and password — get a secure token automatically
- **Auto-login after signup** — no need to log in again after registering
- **Token refresh** — sessions are kept alive automatically without re-logging in
- Passwords are **securely hashed** (never stored in plain text)

---

### 👥 2. Groups (Workspaces)
- **Team Leads** can create a new group/workspace for their team
- Each group links to a **Git repository**
- View all groups you belong to from the dashboard
- Groups track members, tasks, commits, and conflicts together

---

### 📩 3. Invite System
- Team Leads can **generate invite links** for their group
- Share the link with colleagues — they click it and **preview the group** before joining
- Invites can be **revoked** at any time by the Team Lead
- Multiple invite links can exist per group simultaneously

---

### 👨‍👩‍👧‍👦 4. Member Management
- View all members inside a group
- **Team Leads can approve or reject** member join requests
- Members are tagged with their approval status (pending / approved / rejected)

---

### ✅ 5. Task Board
- Team Leads can **assign tasks** to specific group members
- Each task has a **title, description, due date**, and optional **checklist**
- Tasks move through three stages: `TODO → IN PROGRESS → COMPLETED`
- Members can **tick off checklist items** as they complete sub-tasks
- Filter tasks by **assignee** or **status**

---

### 🔁 6. Git Activity Viewer
- Connect a Git repo URL to your group
- Click **"Sync"** to pull in the latest commits from the repository
- Browse **commit history** with author name, message, branch, and timestamp
- Filter commits by **branch name**

---

### ⚠️ 7. Merge Conflict Prediction
- Trigger an **analysis between two branches** (e.g. `feature/login` vs `main`)
- DevSync checks for overlapping file changes that could cause merge conflicts
- Results are delivered **live via WebSocket** — no page refresh needed
- View a **history of past predictions** with risk scores
- Background scans run **automatically every 2 hours**

---

### 📜 8. Activity Logs
- Every important action in the group is **automatically recorded**
- View a team-wide **timeline of developer activity**
- Filter logs by **specific member**
- Useful for retrospectives and accountability

---

## 🛠 Tech Stack

### Backend
| Component | Technology |
|-----------|-----------|
| Framework | Spring Boot 3.2 |
| Language | Java 21 |
| Database | MongoDB |
| Authentication | JWT (JSON Web Tokens) |
| Real-time | WebSocket (STOMP) |
| API Docs | Swagger / OpenAPI |
| Build Tool | Maven |

### Frontend
| Component | Technology |
|-----------|-----------|
| Framework | React + TypeScript |
| Styling | TailwindCSS (VS Code dark theme) |
| State Management | Zustand |
| HTTP Client | Axios |
| Routing | React Router v6 |
| Build Tool | Vite |

---

## 🚀 Getting Started

### Prerequisites

Make sure you have the following installed:

- [Java 21+](https://adoptium.net/)
- [Maven](https://maven.apache.org/)
- [MongoDB](https://www.mongodb.com/try/download/community) (running on `localhost:27017`)
- [Node.js 18+](https://nodejs.org/)

### 1. Clone the Repository

```bash
git clone https://github.com/your-username/GitGuardianX.git
cd GitGuardianX
```

### 2. Start the Backend

```bash
# Kill any existing Java process first (Windows)
taskkill /f /im java.exe

# Run the Spring Boot backend
mvn spring-boot:run
```

Backend runs at: **http://localhost:8080**

> 💡 MongoDB must be running first. API docs are at `http://localhost:8080/swagger-ui.html`

### 3. Start the Frontend

```bash
cd frontend

# Install dependencies (Windows — sets ComSpec for npm)
$env:ComSpec = "C:\Windows\System32\cmd.exe"; npm install

# Start the dev server
$env:ComSpec = "C:\Windows\System32\cmd.exe"; npm run dev
```

Frontend runs at: **http://localhost:5173**

---

## 📡 API Overview

All APIs are protected by JWT. Include `Authorization: Bearer <token>` in every request after logging in.

### Authentication
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Create a new account |
| POST | `/api/auth/login` | Login and receive tokens |
| POST | `/api/auth/refresh` | Refresh an expired access token |

### Groups
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/groups` | List all my groups |
| POST | `/api/groups` | Create a group *(Team Lead only)* |
| GET | `/api/groups/{id}` | View a specific group |
| GET | `/api/groups/{id}/members` | List group members |
| PUT | `/api/groups/{id}/members/{userId}/status` | Approve/reject a member |

### Invites
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/groups/{id}/invites` | Generate an invite link |
| GET | `/api/groups/{id}/invites` | List all invites |
| DELETE | `/api/groups/{id}/invites/{token}` | Revoke an invite |
| GET | `/api/invite/{token}` | Preview invite (public) |
| POST | `/api/invite/{token}/join` | Join group via invite |

### Tasks
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/groups/{id}/tasks` | Assign a task |
| GET | `/api/groups/{id}/tasks` | List tasks (filter by status/assignee) |
| PATCH | `/api/groups/{id}/tasks/{taskId}/status` | Update task status |
| PATCH | `/api/groups/{id}/tasks/{taskId}/items/{itemId}` | Tick a checklist item |

### Git & Merge Conflict
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/groups/{id}/git/sync` | Pull latest commits |
| GET | `/api/groups/{id}/git/commits` | Browse commit history |
| POST | `/api/groups/{id}/predictions/analyze` | Analyze conflict risk |
| GET | `/api/groups/{id}/predictions` | View prediction history |

### Activity Logs
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/groups/{id}/activities` | Log an activity |
| GET | `/api/groups/{id}/activities` | View group activity feed |
| GET | `/api/groups/{id}/activities/members/{memberId}` | Filter by member |

### WebSocket
| Event | Topic | Description |
|-------|-------|-------------|
| Subscribe | `/topic/groups/{id}/predictions` | Live conflict predictions |
| Subscribe | `/topic/groups/{id}/activity` | Live activity feed |

---

## 🗂 Project Structure

```
GitGuardianX/
├── src/main/java/com/devsync/
│   ├── config/           # Security, Redis, CORS, WebSocket config
│   ├── controller/       # REST API endpoints
│   ├── domain/
│   │   ├── entity/       # MongoDB document models
│   │   └── enums/        # Role, TaskStatus, ApprovalStatus
│   ├── dto/
│   │   ├── request/      # Input data shapes
│   │   └── response/     # Output data shapes
│   ├── exception/        # Global error handling
│   ├── repository/       # MongoDB data access
│   ├── security/         # JWT filter, UserDetails
│   ├── service/          # Business logic
│   └── websocket/        # Real-time broadcast
│
├── frontend/
│   ├── src/
│   │   ├── pages/        # UI screens (Dashboard, Groups, Tasks...)
│   │   ├── components/   # Reusable layout components
│   │   ├── services/     # API + WebSocket clients
│   │   ├── store/        # Zustand state (auth, app)
│   │   └── App.tsx       # Routing
│   └── package.json
│
└── README.md
```

---

## 👥 User Roles

| Role | What They Can Do |
|------|-----------------|
| **Team Lead** | Create groups, assign tasks, generate invites, approve members, trigger Git sync |
| **Developer (Member)** | View group, update task status, log activity, view commits and predictions |

---

## 🔒 Security Notes

- All passwords are hashed with **BCrypt** (strength 12)
- Access tokens expire in **24 hours**, refresh tokens in **7 days**
- Every endpoint except `/api/auth/**` and invite previews requires a valid JWT
- Role-based access is enforced on the backend — the frontend respects it too

---

## 📝 License

This project is for educational and personal use.

---

*Built with ❤️ using Spring Boot + React*
