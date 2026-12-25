# ActionX — Corporate Action Lifecycle & Operations Platform

ActionX is an enterprise-grade financial operations control tower for processing corporate action lifecycles, ISO15022 SWIFT messages, portfolio entitlements, client instructions, cash/stock settlements, position reconciliation, Spring Batch bulk processing, and GenAI operational intelligence (RAG + MCP + LangGraph).

---


https://github.com/user-attachments/assets/734f3e9e-5905-4947-975b-f6d0f9c4e236




## Key Architecture & Features

### 1. Enterprise GenAI Architecture (RAG + MCP + LangGraph)
- **RAG (Knowledge Retrieval)**: `RagService.java` indexes `docs/ai/actionx-knowledge-base.md` into section chunks in Supabase PostgreSQL (`pgvector`), retrieving semantic context dynamically via similarity scoring.
- **MCP (Model Context Protocol Tool Layer)**: `ActionXMcpToolService.java` exposes 9 READ-ONLY tools (`search_events`, `get_event`, `search_messages`, `get_linked_messages`, `get_entitlements`, `get_settlement`, `search_reconciliation_breaks`, `get_work_queue`, `search_actionx_knowledge`).
- **MCP Security Guard**: `McpSecurityGuard.java` enforces Spring Security JWT authorities (`EVENT_VIEW`, `RECON_VIEW`, `MESSAGE_VIEW`, `ENTITLEMENT_VIEW`, `SETTLEMENT_VIEW`, `AI_USE`) prior to tool execution. Unauthorized queries are blocked with `ACCESS_DENIED`.
- **LangGraph Multi-Step Orchestrator**: `ActionXAgentOrchestrator.java` combines live database context, RAG knowledge, and Gemini 3.6 Flash reasoning into grounded answers with clear source citations (`[ActionX Data]`, `[ActionX Knowledge]`, `[External Information]`).

### 2. ActionX MCP Read-Only Tools & Permissions

| MCP Tool Name | Tool Description | Spring Security Authority |
| :--- | :--- | :--- |
| `search_events(query)` | Search corporate action events by ISIN, ref, security | `EVENT_VIEW` |
| `get_event(eventRefOrId)` | Retrieve specific event details by eventRef or UUID | `EVENT_VIEW` |
| `search_messages(query)` | Search ISO 15022 SWIFT market messages | `MESSAGE_VIEW` |
| `get_linked_messages(eventRef)` | Get SWIFT MT564/MT565/MT566 messages linked to event | `MESSAGE_VIEW` |
| `get_entitlements(eventRefOrId)` | Retrieve calculated entitlements and tax withholding | `ENTITLEMENT_VIEW` |
| `get_settlement(eventRefOrId)` | Retrieve expected vs actual cash settlement records | `SETTLEMENT_VIEW` |
| `search_reconciliation_breaks(status)` | Query open position or cash reconciliation breaks | `RECON_VIEW` |
| `get_work_queue(assignedTo)` | Query assigned work queue exception items | `EVENT_VIEW` |
| `search_actionx_knowledge(query)` | Retrieve semantic RAG chunks from knowledge base | `AI_USE` |

### 3. Hybrid Event-Driven & Bulk Processing Architecture
- **Kafka (Real-Time Event Streaming)**: Handles real-time, low-latency streaming of individual SWIFT MT564/MT565/MT566 market message ingestion and notification dispatch.
- **Spring Batch (Bulk & Scheduled Chunk Processing)**: Handles high-throughput, chunk-oriented transactional operations (e.g. bulk entitlement calculations across 100,000+ accounts, EOD daily position reconciliation scanning, deadline monitoring, and Elasticsearch bulk re-indexing).

### 4. Spring Batch Jobs & Processing UI
- **Processing → Batch Jobs**: Dedicated UI section (`Processing → Batch Jobs`) exposing Spring Batch execution history, status badges (`COMPLETED`, `STARTED`, `FAILED`), read/written/skipped record counters, step execution details, and **[ ▶ Run Job ]** / **[ 🔁 Rerun ]** controls.
- **Available Spring Batch Jobs**:
  1. `EntitlementCalculationJob`: Chunk-oriented calculation of gross/tax/net entitlements across portfolio positions.
  2. `DailyReconciliationJob`: EOD comparison of expected vs actual settlement balances and break creation.
  3. `DeadlineMonitoringJob`: Evaluates election cut-off dates and updates Work Queue warnings.
  4. `ElasticsearchReindexJob`: Bulk re-indexes PostgreSQL event entities into Elasticsearch search indexes safely.

### 5. Primary Navigation & Universal Light Theme
- **Primary Navigation**: `Dashboard` → `Events` → `SWIFT Messages` → `Processing` → `Ask AI` → `Administration`.
- **Light Theme & Crisp Design**: Clean white background (`#ffffff`), deep black slate text (`#0f172a`), red callouts for critical deadlines/breaks, and vibrant Red/Green/Blue interactive action buttons with hover animations.

### 6. Event-Centric AI & Document Hub (Inside Event Details)
- **Embedded Document Intelligence**: All notification templates, PDF document uploads, document RAG Q&A, and AI Anomaly Auditor tools are located directly inside specific Corporate Action Events under tab **7. Notification Templates & AI Document Hub**.
- **Template Version Locking**: Record immutable template versions (e.g. `v1.0`) on events to ensure historical audit trail integrity.

### 7. Pure Database Architecture & Sample Test Data
- **Pure DB Pipeline**: System initializes with zero dummy business data. All data flows strictly from PostgreSQL inserted via SWIFT message ingestion, Position XML uploads, or user actions.
- **Sample Data Suite**: Dedicated sample data folder **[sample-data/](file:///d:/ActionX/sample-data/)** containing authentic SWIFT MT564/MT565/MT566 files and Position XML payloads.
- **Testing Guide**: Step-by-step lifecycle test guide in **[docs/lifecycle-testing-guide.md](file:///d:/ActionX/docs/lifecycle-testing-guide.md)**.

### 8. Single Master Supabase SQL File
- **Canonical Database Script**: **[supabase_schema.sql](file:///d:/ActionX/supabase_schema.sql)** is the single, authoritative SQL script containing all table DDLs, `pgvector` extensions, Spring Batch meta-tables, Row Level Security (RLS) policies, and security seed data.

---

---

## Runtime Configuration & Database Architecture

ActionX backend inspects and loads configuration at startup using the following source of truth:

1. **System Environment Variables**: OS environment variables (e.g., `DATABASE_URL`, `SUPABASE_URL`, `SUPABASE_SERVICE_KEY`, `GEMINI_API_KEY`) take highest precedence.
2. **Local `.env` Configuration File**: Loaded at startup by `ActionXApplication.java`. `.env` is ignored by Git.
3. **`.env.example` Template**: Committed template containing setup placeholders. `.env.example` is **never loaded** as runtime configuration.
4. **Supabase Authoritative Architecture**: ActionX connects to **Supabase PostgreSQL** as its single database. Local PostgreSQL containers are disabled. Document uploads are stored in **Supabase Storage** (`actionx-documents`).

---

## Environment Setup & Credentials Guide

1. **Generate Local Environment Configuration**:
   ```powershell
   # Copy template to create untracked runtime .env file
   cp .env.example .env
   ```

2. **Configure Supabase & AI Properties in `.env`**:
   ```properties
   SPRING_PROFILES_ACTIVE=local

   # Supabase PostgreSQL Database Connection
   DATABASE_URL=jdbc:postgresql://db.your-project.supabase.co:5432/postgres
   DATABASE_USERNAME=postgres.your-project
   DATABASE_PASSWORD=your-supabase-db-password

   # Supabase Object Storage Configuration
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_SERVICE_KEY=your-supabase-service-role-key
   SUPABASE_STORAGE_BUCKET=actionx-documents

   # Gemini 3.6 Flash Reasoning Engine
   LLM_ENABLED=true
   LLM_PROVIDER=gemini
   GEMINI_API_KEY=your-gemini-api-key
   LLM_API_KEY=your-gemini-api-key
   LLM_MODEL=gemini-3.6-flash
   EMBEDDING_MODEL=text-embedding-004
   ```

3. **Initialize Database Schema**:
   Copy and run [supabase_schema.sql](file:///d:/ActionX/supabase_schema.sql) in your **Supabase SQL Editor** to establish all table DDLs, `pgvector` extensions, Spring Batch meta-tables, RLS security policies, and security seed data.

---

## Quickstart Guide

### 1. Launch Backend Service

```powershell
cd backend
mvn spring-boot:run
```

During startup, Spring Boot with profile `local` will display:
- `Successfully loaded runtime environment properties from ...\.env`
- `HikariPool-1 - Added connection org.postgresql.jdbc.PgConnection` pointing to Supabase PostgreSQL.

### 2. Launch Frontend Application

```powershell
cd frontend
npm install
npm start
```

Access the application in your browser at: `http://localhost:4200`

