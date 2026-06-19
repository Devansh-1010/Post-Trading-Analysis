# PostTrade Analytics Platform

A full-stack platform for processing completed stock trades and generating performance analytics, risk metrics, and portfolio insights for traders.

Built as a **modular Spring Boot monolith** with a **React dashboard**, backed by **PostgreSQL**, **Redis**, and **RabbitMQ**.

---

## Features

- **Trade management** — create, view, update, delete, and bulk-import trades (CSV)
- **Portfolio analytics** — realized P&L, open positions, portfolio summaries
- **Performance metrics** — win rate, average profit/loss, risk-reward ratio, monthly returns
- **Reporting** — synchronous daily reports and asynchronous monthly CSV exports
- **Caching** — Redis cache-aside for frequently accessed analytics

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Java 21, Spring Boot 3.3 |
| Database | PostgreSQL 16, Flyway |
| Cache | Redis 7 |
| Queue | RabbitMQ 3 |
| Frontend | React 18, Vite, TypeScript, Tailwind CSS, Recharts |
| Deployment | Docker, Docker Compose |

---

## Quick Start

### Prerequisites

- Docker and Docker Compose

### Run the full stack

```bash
docker compose up --build
```

| Service | URL |
|---------|-----|
| Dashboard | http://localhost:3000 |
| Backend API | http://localhost:8080/api |
| RabbitMQ Management | http://localhost:15672 (guest/guest) |
| Health check | http://localhost:8080/actuator/health |

Demo user `userId=1` is pre-seeded with sample trades (INFY, TCS, RELIANCE).

### Try the interactive flows

1. Open **Dashboard** — view P&L, win rate, monthly chart, open positions
2. Go to **Trades** — add a trade or import [`sample-trades.csv`](sample-trades.csv)
3. Return to **Dashboard** — metrics refresh after trade mutations (cache invalidated)
4. Go to **Reports** — generate a monthly CSV report and download when complete

---

## Architecture

```mermaid
flowchart TB
  subgraph client [Client]
    ReactDashboard[ReactDashboard]
  end
  subgraph backend [SpringBootMonolith]
    TradeModule[TradeModule]
    AnalyticsModule[AnalyticsModule]
    ReportModule[ReportModule]
  end
  subgraph infra [Infrastructure]
    PostgreSQL[(PostgreSQL)]
    Redis[(Redis)]
    RabbitMQ[RabbitMQ]
  end
  ReactDashboard -->|REST| TradeModule
  ReactDashboard -->|REST| AnalyticsModule
  ReactDashboard -->|REST| ReportModule
  TradeModule --> PostgreSQL
  AnalyticsModule --> PostgreSQL
  AnalyticsModule --> Redis
  ReportModule --> RabbitMQ
  ReportModule --> PostgreSQL
```

---

## Interactive Flows

### Trade Ingestion Flow

When a user submits a trade or imports a CSV file, the Trade module validates input, persists the trade, updates open positions using average-cost accounting, and invalidates cached analytics.

```mermaid
sequenceDiagram
  participant User
  participant React
  participant TradeAPI
  participant DB as PostgreSQL
  participant Redis
  User->>React: Submit trade or import CSV
  React->>TradeAPI: POST /api/trades
  TradeAPI->>TradeAPI: Validate symbol qty price type
  TradeAPI->>DB: Insert trade and update positions
  TradeAPI->>Redis: Evict portfolio_summary monthly_pnl performance keys
  TradeAPI-->>React: 201 Created
  React-->>User: Updated trade list
```

### Analytics Request Flow (Cache Hit / Miss)

Analytics endpoints use a cache-aside pattern with a 5-minute TTL. Trade mutations evict stale cache entries.

```mermaid
sequenceDiagram
  participant React
  participant AnalyticsAPI
  participant Redis
  participant DB as PostgreSQL
  React->>AnalyticsAPI: GET /api/analytics/performance?userId=1
  AnalyticsAPI->>Redis: GET performance:1
  alt cache hit
    Redis-->>AnalyticsAPI: cached JSON
  else cache miss
    AnalyticsAPI->>DB: Query trades ordered by executed_at
    AnalyticsAPI->>AnalyticsAPI: Compute win rate risk reward
    AnalyticsAPI->>Redis: SET with 5 min TTL
  end
  AnalyticsAPI-->>React: Performance metrics JSON
```

### Position Update Flow (Average Cost)

```mermaid
flowchart LR
  subgraph buyFlow [BUY]
    B1[Read current position] --> B2["newQty = oldQty + buyQty"]
    B2 --> B3["newAvg = weighted average cost"]
    B3 --> B4[Save position]
  end
  subgraph sellFlow [SELL]
    S1[Read current position] --> S2{qty sufficient?}
    S2 -->|no| S3[Reject oversell 400]
    S2 -->|yes| S4["realizedPnL = sellPrice - avgCost * qty"]
    S4 --> S5[Reduce quantity]
    S5 --> S6[Delete position if qty is zero]
  end
```

### Async Monthly Report Flow

Large monthly reports are enqueued to RabbitMQ and processed by a background worker.

```mermaid
stateDiagram-v2
  [*] --> PENDING: POST /api/reports/monthly
  PENDING --> PROCESSING: Worker consumes message
  PROCESSING --> COMPLETED: CSV written to disk
  PROCESSING --> FAILED: Error during generation
  COMPLETED --> [*]: GET /api/reports/jobId/download
  FAILED --> [*]
```

```mermaid
sequenceDiagram
  participant React
  participant ReportAPI
  participant Queue as RabbitMQ
  participant Worker
  participant DB as PostgreSQL
  React->>ReportAPI: POST /api/reports/monthly?userId=1
  ReportAPI->>DB: Create job status PENDING
  ReportAPI->>Queue: Publish MonthlyReportMessage
  ReportAPI-->>React: jobId and status PENDING
  loop Poll every 2s
    React->>ReportAPI: GET /api/reports/jobId
    ReportAPI-->>React: status update
  end
  Queue->>Worker: Deliver message
  Worker->>DB: Set status PROCESSING
  Worker->>Worker: Aggregate trades write CSV
  Worker->>DB: Set status COMPLETED file_path
  React->>ReportAPI: GET /api/reports/jobId/download
  ReportAPI-->>React: CSV file
```

### End-to-End User Journey

```mermaid
flowchart TD
  Start([User opens dashboard]) --> ViewMetrics[View P&L win rate chart]
  ViewMetrics --> AddTrade{Add or import trades?}
  AddTrade -->|Manual| PostTrade[POST /api/trades]
  AddTrade -->|CSV| ImportTrade[POST /api/trades/import]
  PostTrade --> CacheEvict[Redis cache evicted]
  ImportTrade --> CacheEvict
  CacheEvict --> RefreshDash[Dashboard refetches analytics]
  RefreshDash --> GenReport{Generate report?}
  GenReport -->|Daily| DailySync[POST /api/reports/daily sync JSON]
  GenReport -->|Monthly| MonthlyAsync[POST /api/reports/monthly async]
  MonthlyAsync --> PollStatus[Poll job status]
  PollStatus --> DownloadCSV[Download CSV]
  DailySync --> Done([Done])
  DownloadCSV --> Done
```

---

## Database Schema

```mermaid
erDiagram
  USERS ||--o{ TRADES : has
  USERS ||--o{ POSITIONS : holds
  USERS ||--o{ REPORT_JOBS : requests
  USERS {
    bigint id PK
    varchar email
  }
  TRADES {
    bigint id PK
    bigint user_id FK
    varchar symbol
    varchar trade_type
    int quantity
    decimal price
    timestamp executed_at
  }
  POSITIONS {
    bigint id PK
    bigint user_id FK
    varchar symbol
    int quantity
    decimal average_price
  }
  REPORT_JOBS {
    bigint id PK
    bigint user_id FK
    varchar report_type
    varchar status
    varchar file_path
    text error_message
    timestamp created_at
    timestamp updated_at
  }
```

---

## API Reference

All endpoints accept `userId` as a query parameter (demo mode — no auth in v1).

### Trades

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/trades` | Create a trade |
| `GET` | `/api/trades?userId=1` | List trades (paginated) |
| `GET` | `/api/trades/{id}` | Get trade by ID |
| `PUT` | `/api/trades/{id}` | Update a trade |
| `DELETE` | `/api/trades/{id}` | Delete a trade |
| `POST` | `/api/trades/import?userId=1` | Bulk CSV import |

**Create trade**

```bash
curl -X POST http://localhost:8080/api/trades \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "symbol": "INFY",
    "type": "BUY",
    "quantity": 10,
    "price": 1500,
    "timestamp": "2025-01-01T10:00:00"
  }'
```

**CSV import format** (header row required):

```text
symbol,type,quantity,price,timestamp
INFY,BUY,10,1500.00,2025-01-01T10:00:00
```

### Analytics

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/analytics/summary?userId=1` | Portfolio summary |
| `GET` | `/api/analytics/performance?userId=1` | Win rate, risk-reward |
| `GET` | `/api/analytics/monthly-returns?userId=1` | Monthly realized P&L |
| `GET` | `/api/analytics/sector-performance?userId=1` | Symbol-level P&L |
| `GET` | `/api/positions?userId=1` | Open positions |

**Example — performance metrics**

```bash
curl "http://localhost:8080/api/analytics/performance?userId=1"
```

```json
{
  "userId": 1,
  "winRate": 50.00,
  "averageProfit": 1000.00,
  "averageLoss": -500.00,
  "riskRewardRatio": 2.00,
  "winningTrades": 1,
  "losingTrades": 1,
  "totalRoundTrips": 2
}
```

### Reports

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/reports/daily?userId=1` | Sync daily summary |
| `POST` | `/api/reports/monthly?userId=1` | Enqueue monthly CSV job |
| `GET` | `/api/reports/{jobId}` | Job status |
| `GET` | `/api/reports/{jobId}/download` | Download CSV |

**Example — enqueue monthly report**

```bash
curl -X POST "http://localhost:8080/api/reports/monthly?userId=1"
```

---

## Metric Formulas

| Metric | Formula |
|--------|---------|
| Total P&L | Sum of realized P&L from all SELL trades (average-cost basis) |
| Win Rate | Profitable round-trips / Total round-trips × 100 |
| Average Profit | Total profit from winning trades / Winning trades |
| Average Loss | Total loss from losing trades / Losing trades |
| Risk-Reward | Average profit / \|Average loss\| |

**Redis cache keys:**

```text
portfolio_summary:{userId}
monthly_pnl:{userId}
performance:{userId}
```

---

## Project Structure

```text
Post-Trading-Analysis/
├── backend/                 # Spring Boot monolith
│   ├── src/main/java/com/posttrade/
│   │   ├── trade/           # Trade CRUD, positions, CSV import
│   │   ├── analytics/       # Metrics, caching
│   │   ├── report/          # Async report generation
│   │   ├── user/            # User entity
│   │   ├── config/          # Redis, RabbitMQ, CORS
│   │   └── common/          # Exception handling
│   └── src/main/resources/db/migration/
├── frontend/                # React dashboard
│   └── src/
│       ├── pages/           # Dashboard, Trades, Reports
│       ├── components/      # Layout, MetricCard
│       └── api/             # Axios client
├── docker-compose.yml
├── sample-trades.csv
└── plan.md
```

---

## Local Development (without full Docker)

### 1. Start infrastructure only

```bash
docker compose up postgres redis rabbitmq
```

### 2. Run backend

Requires JDK 21 and Maven:

```bash
cd backend
mvn spring-boot:run
```

### 3. Run frontend

Requires Node 20+:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 (API proxied via `VITE_API_URL=http://localhost:8080/api`).

Copy [`.env.example`](.env.example) to configure environment variables.

---

## Testing

```bash
# Backend unit tests
cd backend && mvn test

# Frontend production build
cd frontend && npm run build
```

Unit tests cover position oversell rejection and analytics metric calculations.

---

## Limitations (v1)

- No authentication — `userId` is passed as a query parameter for demo purposes
- Sector performance groups by symbol (no sector metadata yet)
- Kubernetes deployment not included (Docker Compose only)

---

## Future Enhancements

- Broker API integrations (Zerodha, Upstox)
- Real-time market data ingestion
- Portfolio risk analysis
- Strategy backtesting engine
- JWT authentication
- Kubernetes deployment manifests

---

## License

MIT
