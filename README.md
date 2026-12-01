# 🎯 Goal Decomposition Engine

A full-stack, **100% free, 100% local, rule-based** system that takes a user-defined goal (e.g., *"Learn Web Development"*) and automatically decomposes it into a structured, executable hierarchy of tasks — complete with priorities, topological dependencies, time estimates, importance scoring, interactive progress tracking, and execution tracing.

> **Zero External AI/ML models. No OpenAI/Gemini/Anthropic API keys. Zero cloud billing.**
> Every decomposition is produced deterministically in milliseconds via whole-word keyword matching, verb template extraction, and heuristic fallbacks over a customizable dataset (`rules.json`).

🌐 **Live demo:** **[https://goalll.onrender.com/](https://goalll.onrender.com/)** (hosted on Render; see [Deployment](#-deployment-guide))

---

## 🚀 Live Preview & Quick Start

### 1. Requirements
- **Java 17+** (`java -version`)
- **Apache Maven** (`mvn -version`)

### 2. Run with 1-Click (Windows)
Double-click `run.bat` or run:
```cmd
run.bat
```

### 3. Run on Linux / macOS
```bash
chmod +x run.sh
./run.sh
```

### 4. Or Run Manually via Maven
```bash
mvn clean spring-boot:run
```

### 5. Open in Your Browser
Visit: **[http://localhost:8080](http://localhost:8080)**

---

## 🛠️ Tech Stack & Constraints Compliance

| Requirement | Implementation | Compliance |
| :--- | :--- | :--- |
| **Backend** | Java 17 + Spring Boot 3.2.5 (Maven) | ✅ 100% Free / Standard |
| **Frontend** | Vanilla HTML5 + Modern CSS3 + Vanilla JavaScript (ES6+) | ✅ Zero React / Frameworks |
| **Database** | SQLite JDBC Driver (`goal_decomposition.db`) | ✅ Zero Server Setup / Zero Cost |
| **Engine** | Deterministic Keyword Rules + Verb Heuristics | ✅ No OpenAI / No Gemini / No ML |
| **Tests** | JUnit 5 + MockMvc Integration Suite | ✅ 48 Automated Tests Passing (27 Unit + 21 Integration) |

---

## 🧠 How the Rule-Based Decomposition Engine Works

The engine (`DecompositionService.java`) operates through a 3-tier deterministic pipeline:

```
                  ┌─────────────────────────────────┐
                  │       User Goal Statement       │
                  │   e.g. "Learn Web Development"  │
                  └────────────────┬────────────────┘
                                   │
                                   ▼
                   [1. Topic Rule Matcher]
         Checks if cleaned string contains a keyword as a whole word
         (e.g., "web development", "python", "guitar", "exam")
                                   │
                    ┌──────────────┴──────────────┐
                 Matched?                       No
                    │                             │
                    ▼                             ▼
         [Curriculum Blueprint]        [2. Verb Template Matcher]
         Handcrafted syllabus tasks    Extracts action verb & remaining topic
         with nested subprojects       (e.g., "build" -> "autonomous drone")  
                                                  │
                                   ┌──────────────┴──────────────┐
                                Matched?                       No
                                   │                             │
                                   ▼                             ▼
                        [Substituted Verb Tasks]       [3. Heuristic Fallback]
                        "Phase 1: Architecture,        6-phase standard goal
                         Requirements & Scope for      execution framework
                         {topic}" ...
                                   │                             │
                                   └──────────────┬──────────────┘
                                                  │
                                                  ▼
                                      [Difficulty Multiplier]
                                      Easy: 0.7x | Med: 1.0x | Hard: 1.5x + Deep-dive
                                                  │
                                                  ▼
                                      [Topological Dependency & Score]
                                      dependsOnTaskId = predecessor
                                      Score = Priority (10..30) + Order Bonus
                                                  │
                                                  ▼
                                      [SQLite Persistence & UI Tree]
```

1. **Topic match**: If the goal contains a topic keyword **as a whole word** (e.g., `web development`, `dsa`, `system design`; a trailing plural `s` is allowed), it loads a hand-written curriculum with nested subtasks per phase. Whole-word matching means "Learn HTML" does not match `ml` and "Learn JavaScript" does not match `java`.
2. **Verb template match**: If no topic matched, it looks for action verbs (`learn`, `build`, `prepare`, `improve`, `start` and synonyms), removes the verb and leading filler words (`a`, `an`, `the`, `my`, `for`, ...) to get `{topic}`, and substitutes it into every phase and sub-step of that verb's template.
3. **Fallback default template**: For arbitrary text, it applies a comprehensive 6-phase project execution framework with contextual in-depth step synthesis.
4. **Depth modes**:
   - `In-Depth Plan` (`depth: "in-depth"`): Decomposes goals into multi-tier trees with concrete, step-by-step actionable subtasks per phase (100% in-depth coverage).
   - `Standard Roadmap` (`depth: "standard"`): Generates a high-level milestone roadmap omitting nested subtasks.
5. **Difficulty scaling**:
   - `Easy`: Multiplies estimated days by **0.7x**
   - `Medium`: Standard baseline **1.0x**
   - `Hard`: Multiplies estimated days by **1.5x** and appends an advanced deep-dive phase with dedicated sub-steps.
   - A phase with sub-steps always takes the **sum of its sub-steps' days**; the goal total is the sum of its phases.
6. **Dependencies (`dependsOnTaskId`)**: Siblings are chained sequentially at every level of the tree (e.g. *Learn CSS* comes after *Learn HTML*; sub-step 1.2 comes after 1.1).
7. **Scoring formula**: 
   $$\text{Score} = \text{PriorityWeight} (\text{HIGH}=30, \text{MED}=20, \text{LOW}=10) + \max(0, 10 - \text{positionIndex})$$

---

## 🔌 API Endpoints

All endpoints support both root paths (as specified in evaluation guidelines) and `/api` prefixes:

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/goal` or `/api/goal` | Submit a goal with optional `difficulty` and `depth`; runs decomposition & saves tree |
| `GET` | `/tasks/{goalId}` or `/api/tasks/{goalId}` | Fetch decomposed tasks for an existing goal |
| `GET` | `/goals` or `/api/goals` | List all submitted goals for history sidebar |
| `PATCH` | `/tasks/{taskId}/toggle` or `/api/tasks/{taskId}/toggle` | Flip completion; cascades to sub-steps and re-evaluates the parent phase. Returns every changed task in `updated` |
| `DELETE` | `/goals/{goalId}` or `/api/goals/{goalId}` | Delete a goal and its associated tasks |

Validation: `title` is required (max 200 chars); `difficulty` must be `easy`/`medium`/`hard` and `depth` must be `standard`/`in-depth` (case-insensitive, `null` = default). Errors return `{"error": "..."}` with 400 (bad input), 404 (unknown id/path), 405, 415 or 500.

### Example Request (POST /goal)
```json
{
  "title": "Learn Web Development",
  "difficulty": "medium",
  "depth": "in-depth"
}
```

### Example Response
```json
{
  "goalId": 1,
  "title": "Learn Web Development",
  "difficulty": "medium",
  "depth": "in-depth",
  "createdAt": "2026-09-17T18:07:00",
  "totalEstimatedDays": 36,
  "totalTaskCount": 26,
  "completedTaskCount": 0,
  "totalPhaseCount": 5,
  "totalSubtaskCount": 21,
  "matchType": "TOPIC",
  "matchedKeyword": "web development",
  "explanation": "Matched in-depth specialized curriculum for 'web development' with granular execution sub-steps",
  "tasks": [
    {
      "id": 1,
      "description": "Learn HTML",
      "priority": "HIGH",
      "estimatedDays": 4,
      "dependsOnTaskId": null,
      "score": 40.0,
      "completed": false,
      "children": [
        {
          "id": 2,
          "description": "Master document structure, head metadata, and HTML5 semantic tags",
          "priority": "HIGH",
          "estimatedDays": 1,
          "dependsOnTaskId": null,
          "score": 40.0,
          "completed": false,
          "children": []
        },
        {
          "id": 3,
          "description": "Build accessible forms with client-side validation attributes",
          "priority": "HIGH",
          "estimatedDays": 1,
          "dependsOnTaskId": 2,
          "score": 39.0,
          "completed": false,
          "children": []
        }
      ]
    }
  ]
}
```
*(Truncated: the real response contains all 5 phases and every sub-step.)*

### Example Toggle Response (PATCH /tasks/1/toggle)
Ticking a phase also ticks its sub-steps; `updated` lists every task that changed:
```json
{
  "taskId": 1,
  "completed": true,
  "updated": [
    { "taskId": 1, "completed": true },
    { "taskId": 2, "completed": true },
    { "taskId": 3, "completed": true },
    { "taskId": 4, "completed": true },
    { "taskId": 5, "completed": true }
  ]
}
```

### Example Error Response (400)
```json
{ "error": "Difficulty must be one of: easy, medium, hard" }
```

---

## 🗄️ Database Schema (SQLite)

Located at `goal_decomposition.db` (auto-managed via Hibernate). Documented in [`database/schema.sql`](database/schema.sql):

```sql
CREATE TABLE goals (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    title            TEXT NOT NULL,
    difficulty       TEXT NOT NULL,
    created_at       TIMESTAMP NOT NULL,
    match_type       TEXT,
    matched_keyword  TEXT,
    explanation      TEXT,
    depth            TEXT
);

CREATE TABLE tasks (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    description         TEXT NOT NULL,
    parent_id           INTEGER,          -- Hierarchical tree self-reference
    goal_id             INTEGER NOT NULL, -- Foreign key to goals
    priority            TEXT NOT NULL,    -- HIGH | MEDIUM | LOW
    order_index         INTEGER NOT NULL,
    estimated_days      INTEGER NOT NULL,
    depends_on_task_id  INTEGER,          -- Sequential dependency
    score               REAL NOT NULL,
    completed           BOOLEAN NOT NULL DEFAULT 0,
    FOREIGN KEY (goal_id) REFERENCES goals(id),
    FOREIGN KEY (parent_id) REFERENCES tasks(id),
    FOREIGN KEY (depends_on_task_id) REFERENCES tasks(id)
);
CREATE INDEX idx_tasks_goal_id   ON tasks(goal_id);
CREATE INDEX idx_tasks_parent_id ON tasks(parent_id);
```

---

## ⚙️ Configuration (environment variables)

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `PORT` | `8080` | HTTP port |
| `DB_PATH` | `goal_decomposition.db` | SQLite file location |
| `SPRING_DATASOURCE_URL` | `jdbc:sqlite:${DB_PATH}` | Full JDBC URL (overrides `DB_PATH`) |
| `APP_CORS_ALLOWED_ORIGINS` | `*` | Comma-separated origins allowed to call the API from another site |

---

## 🧪 Automated Testing

Execute the complete JUnit 5 and Spring Boot MockMvc integration test suite:
```bash
mvn clean test
```
48 test cases (27 unit + 21 integration) validate:
- Direct topic rule matching & subtask nesting
- Whole-word keyword matching (no false positives like "HTML" -> "ml", "JavaScript" -> "java")
- Verb template extraction (verb and filler words stripped from the topic)
- Default fallback execution, including null / symbol-only titles
- Difficulty multiplier logic, hard-mode deep dive task, phase days = sum of sub-step days
- Sequential dependency chaining & scoring (in memory and with real database ids)
- REST API contracts (`/goal`, `/tasks/{id}`, `/goals`, `/tasks/{id}/toggle`, `DELETE /goals/{id}`)
- Error handling: 400 for bad JSON / bad ids / invalid values, 404, 405, 415
- Completion cascade (phase <-> sub-steps) and delete removing all tasks

Integration tests run with the `test` profile (`src/test/resources/application-test.properties`), so they use a throwaway database under `target/` and never touch `goal_decomposition.db`.

---

## 🎨 Frontend Features
- **Engine Execution Trace**: Live diagnostic card reporting matched rule, keyword, explanation, and $0.00 cost.
- **Interactive Checkboxes**: Click any checkbox to mark a task completed; persists to SQLite via `PATCH /tasks/{id}/toggle`. Ticking a phase ticks all its sub-steps, and a phase completes automatically when all its sub-steps are done.
- **Live Progress Bar**: Dynamic percent recalculation based on completed tasks.
- **Tree Visualization**: Distinct parent-child branches, expandable/collapsible sub-steps, priority pills, and dependency chips ("After step 1.2").
- **Filter Tabs**: Toggle between `All Tasks`, `Pending`, and `Completed` (a phase stays visible if any of its sub-steps match).
- **Export Utility**: Download plan as formatted `Markdown Checklist (.md)` or `JSON Tree (.json)`.
- **Goal History**: Sidebar (newest first) with instant search filter (kept after create/delete) and deletion support.

---

## 🎓 College Viva / Evaluation Quick Q&A

**Q1: How does this system decompose goals without an AI model like OpenAI or Gemini?**
> It uses deterministic keyword matching against an extensible JSON dataset (`rules.json`). It analyzes noun topics, detects action verbs, extracts target subjects, applies time/difficulty multipliers, and connects tasks into a directed dependency tree.

**Q2: How does the tree hierarchy work in the database?**
> The `tasks` table uses an adjacency list pattern with a nullable `parent_id` column referencing another `tasks(id)`. When building the response, `GoalService.java` converts the flat list into a nested `TaskNode` tree recursively.

**Q3: How are dependencies handled?**
> Each task stores `depends_on_task_id`, pointing to the previous sibling (its prerequisite). Because ids only exist after saving, `GoalService.persistTree` saves tasks parents-first and uses an `IdentityHashMap` to map each in-memory node to its new database id. Dependencies are advisory: the UI shows them ("After step 1.2") but does not block ticking a task out of order.

**Q4: What happens when the input is invalid?**
> Bean Validation on `GoalRequest` (`@NotBlank`, `@Size(max=200)`, `@Pattern`) rejects bad input, and `GlobalExceptionHandler` turns every exception into a JSON `{"error": ...}` with the right status: 400 for bad input or malformed JSON, 404 for unknown ids, 405 for a wrong HTTP method, 415 for a wrong content type, and 500 (details logged, not shown) for anything unexpected.

**Q5: How would you scale it?**
> Move from SQLite to PostgreSQL, run several stateless app instances behind a load balancer, add authentication and pagination, and cache plans (the engine is deterministic).

---

## 🚢 Deployment Guide

### Live Deployment: Render
The app is hosted on **[Render](https://render.com/)** at **[https://goalll.onrender.com/](https://goalll.onrender.com/)**. It is deployed as a Docker web service built from the included `Dockerfile`.

How it is set up (and how to reproduce it):
1. Push this repository to **GitHub**.
2. On Render: **New +** -> **Web Service** -> select the GitHub repository.
3. Choose the **Docker** runtime. Render detects the `Dockerfile`, builds the JAR in stage 1 and runs it on a slim JRE in stage 2.
4. Render injects the `PORT` environment variable and the app listens on it (`server.port=${PORT:8080}`). No other configuration is required.
5. Click **Deploy**. With **auto-deploy** enabled, every push to the connected branch triggers a new build and deploy.

Things to know about the Render deployment:
- **Cold starts**: free Render instances sleep after a period of inactivity. The first request afterwards can take up to about a minute while the container starts.
- **Data persistence**: the SQLite file lives inside the container (`/app/data/goal_decomposition.db`). On the free plan the filesystem is ephemeral, so saved goals are lost when the service restarts or redeploys. To keep data, attach a Render **persistent disk** mounted at `/app/data` (paid plans) or move to a managed database such as Render PostgreSQL.
- **Single instance**: SQLite allows one writer, so the service should run as one instance. Scaling out requires a server database first.

### Other Hosting Options (Railway / Koyeb)
The same Docker setup works on [Railway](https://railway.app/) or Koyeb: create a web service from the GitHub repo, choose Docker, and deploy.

### Option 2: Docker Compose (Any Server or VPS)
Run directly with persistent storage:
```bash
docker compose up -d --build
```
Access at: `http://localhost:8080` (or `http://your-server-ip:8080`).

### Option 3: Traditional Linux VPS / AWS EC2 / DigitalOcean
1. Install Java 17 (or newer):
   ```bash
   sudo apt update && sudo apt install -y openjdk-17-jre-headless
   ```
2. Build the executable JAR:
   ```bash
   mvn clean package -DskipTests
   ```
3. Run as background service:
   ```bash
   nohup java -jar target/goal-decomposition-engine.jar --server.port=8080 > app.log 2>&1 &
   ```

