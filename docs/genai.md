# ActionX — Enterprise GenAI Architecture (RAG + MCP + LangGraph)

This document provides technical documentation for the enterprise GenAI integration in ActionX, combining **RAG (Knowledge Base Retrieval)**, **MCP (Model Context Protocol Live Data Tools)**, and **LangGraph Multi-Step Agent Workflows**.

---

## 🏗️ High-Level GenAI Architecture

```text
                               ASK AI
                                 │
                                 ▼
                     Agent / Orchestrator (LangGraph)
                                 │
                  ┌──────────────┴──────────────┐
                  │                             │
                 RAG                           MCP
      (ActionX Knowledge Base)          (ActionX Tools Layer)
                  │                             │
                  ▼                             ▼
        pgvector / Retrieval             Spring Security
         (Document Chunks)               Permission Check
                  │                             │
                  │                             ▼
                  │                    PostgreSQL / Elastic
                  │                             │
                  └──────────────┬──────────────┘
                                 ▼
                          Context Assembly
                                 │
                                 ▼
                       LLM Grounded Generation
                                 │
                                 ▼
                        Response + Sources
```

---

## 💡 Core Principles

1. **RAG = ActionX Product Knowledge**: Documented workflows, corporate action rules, SWIFT MT standards, and platform operational guidelines stored in `docs/ai/actionx-knowledge-base.md` and indexed into vector embeddings in Supabase PostgreSQL (`pgvector`).
2. **MCP = ActionX Live Data Access**: Model Context Protocol tool layer exposing read-only data access to live PostgreSQL entities (`corporate_action_events`, `swift_messages`, `entitlements`, `settlements`, `reconciliation_breaks`, `work_queue_items`).
3. **LLM = Grounded Reasoning & Generation**: Gemini 3.6 Flash reasoning model synthesizing knowledge context + live data to generate grounded, audit-ready operational answers.
4. **MCP Security Boundary**: MCP tools **NEVER** bypass Spring Security or JWT RBAC permissions. All tool invocations pass through `McpSecurityGuard` verifying user authorities prior to execution.

---

## 🔌 ActionX MCP Read-Only Tools

All tools are strictly **READ-ONLY** and enforce Spring Security authorization:

| Tool Name | Description | Required Spring Security Authority |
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

> [!CAUTION]
> **Controlled Write Operations**: Destructive write tools (e.g., `approve_event`, `resolve_reconciliation_break`) are prohibited from un-monitored AI execution and require explicit human-in-the-loop supervisor approval.

---

## 🔄 RAG Pipeline Details

```text
docs/ai/actionx-knowledge-base.md
   ↓
Document Loader (RagService.java)
   ↓
Markdown Section Chunking (## Header)
   ↓
pgvector Embedding Storage (Supabase PostgreSQL)
   ↓
Vector Similarity Retriever
   ↓
Relevant Context
   ↓
LLM Prompt Assembly
```

- **Re-indexing**: Re-index the knowledge base dynamically via `POST /api/ai/rag/reindex`.

---

## 🔐 Security & Auditability

1. **Permission Enforcement (`McpSecurityGuard.java`)**:
   If an unauthorized user (e.g. `ROLE_VIEWER` lacking `RECON_VIEW`) queries reconciliation breaks, the MCP layer returns `ACCESS_DENIED: User 'viewer' lacks required permission RECON_VIEW`.
2. **AI Request Audit (`ai_requests` PostgreSQL Table)**:
   Every Ask AI query records request metadata (`id`, `username`, `question`, `model`, `timestamp`, `status`, `correlationId`).
3. **Secret Protection**: DB credentials, JWT secret keys, Supabase service keys, and LLM API keys are strictly confined to the backend server and never exposed to client-side code.
