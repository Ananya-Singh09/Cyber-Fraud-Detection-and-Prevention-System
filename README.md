# 🛡️ FraudShield — Cyber Fraud Detection and Prevention System

A full-stack payment fraud detection platform. Every transaction is scored in real time by a
rule-based risk engine and **approved, held for review, or blocked**. Suspicious payments
land in an analyst's alert queue. When an analyst confirms fraud, the device is blocklisted
automatically, so the same fraudster is stopped next time.

**Live demo:** https://fraudshield-0j93.onrender.com
(free hosting: the first load after a quiet period takes ~1 minute while the server wakes up)

Demo accounts (all data is synthetic):

| Role | Email | Password | Can |
|---|---|---|---|
| Admin | `admin@cyberfraud.demo` | `Admin@123` | everything, plus blocklist edits, audit log, traffic simulator |
| Fraud analyst | `analyst@cyberfraud.demo` | `Analyst@123` | dashboard, alert queue, all transactions |
| Customer | `riya@cyberfraud.demo` | `Customer@123` | make payments, see own transactions and why they were scored |

## Features

- **Real-time risk engine**: 9 independent rules add points to a 0-100 score; ≥70 blocked, ≥40 held for review
- **JWT authentication** (HS256, BCrypt passwords) with **role-based access**: customer / analyst / admin
- **Alert workflow**: analysts confirm fraud or mark false positives, with notes; confirmed fraud feeds the blocklist
- **Blocklist** for merchants, devices and IPs
- **Dashboard**: decisions per day, block rate, value of fraud prevented, most frequent signals
- **Audit log** of logins (including failed ones), payment decisions, alert resolutions and blocklist changes
- **Traffic simulator**: generates realistic payments with embedded fraud patterns through the real engine
- **Security headers** (CSP, frame-ancestors, referrer policy); stateless API

## The fraud rules

| Rule | Fires when | Points |
|---|---|---|
| Blocklist | merchant, device or IP is blocklisted | 100 |
| Impossible travel | two payments further apart than a plane could fly in the time between them (> 900 km/h) | 40 |
| Card testing | 3+ payments under ₹100 within 15 minutes | 35 |
| High amount | more than 5x the customer's 30-day average, or over ₹2,00,000 | 20-35 |
| Velocity | more than 5 payments in 10 minutes | 25 |
| New device | first payment from a device (25 if over ₹20,000) | 15-25 |
| Foreign location | payment from outside the customer's home country | 20 |
| Risky merchant | gambling, crypto exchange, gift cards | 15 |
| Odd hour | over ₹10,000 between midnight and 5 am IST | 10 |

Rules are Spring beans implementing one interface (`FraudRule`), so adding a rule means
adding one class. Each fired rule records a plain-English reason, e.g.
*"Mathura → London: 6,832 km in 20 min"*, shown to customers and analysts.

## Architecture

```
React (Vite, React Router, Recharts)
        │  JSON + Bearer JWT
        ▼
Spring Boot 3.4 ── Spring Security (JWT filter, roles) ── controllers
        │
        ├── TransactionService ──► FraudEngine ──► 9 FraudRule beans
        │          └── creates FraudAlert when held/blocked
        ├── AlertService (resolve → auto-blocklist) · DashboardService · BlocklistService · AuditService
        └── Spring Data JPA ──► PostgreSQL (H2 for tests)
```

The React app is built into the Spring Boot jar, so one service serves both UI and API.

## Run locally

```bash
docker compose up --build             # PostgreSQL + app on http://localhost:8080
```
Without Docker:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2      # API on :8080 with in-memory H2
cd frontend && npm install && npm run dev                 # UI on :5173 (proxies /api to :8080)
./mvnw verify                                             # unit + integration tests
```

| Variable | Purpose |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection (JDBC URL) |
| `JWT_SECRET` | signing secret - set a long random value |
| `SEED_DEMO` | `true` (default) creates demo users and 3 weeks of synthetic history on an empty DB |

## API (selection)

| | Endpoint | Who |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | anyone |
| POST | `/api/transactions` (scored in real time) | any user |
| GET | `/api/transactions?decision=BLOCKED` | customers see only their own |
| GET | `/api/dashboard/summary`, `/api/alerts` | analyst, admin |
| POST | `/api/alerts/{id}/resolve` | analyst, admin |
| GET/POST/DELETE | `/api/blocklist` | read: analyst; write: admin |
| GET | `/api/audit`, POST `/api/simulate` | admin |

## Tests

`./mvnw verify` runs fraud-engine unit tests (every rule and the score-to-decision mapping)
and full-stack integration tests on H2: login, JWT rejection, role restrictions (a customer
can't read alerts, an analyst can't read the audit log), real-time blocking via the
blocklist, the alert resolution workflow, registration validation and the simulator.
GitHub Actions runs them and builds the frontend on every push.

## Notes

- Production would use a managed secret store, refresh tokens and an ML model alongside the
  rules (the rule hits make good features). The free hosted PostgreSQL is a demo database.
- Tokens are kept in `localStorage` for simplicity; an httpOnly cookie is the stricter option.

Built by Ananya Singh · Java 21 · Spring Boot · Spring Security · JWT · JPA/Hibernate · PostgreSQL · React · Docker · GitHub Actions

## Deployment

Deployed on Render from `render.yaml` (Blueprint): one Docker web service + a managed
PostgreSQL database. Render injects `DATABASE_URL` and generates `JWT_SECRET`, so no secret
is stored in Git. Pushing to `main` redeploys automatically. The free database plan expires
after 30 days; to keep the demo running, upgrade it or point `DATABASE_URL` at another
PostgreSQL host (e.g. Neon's free tier).
