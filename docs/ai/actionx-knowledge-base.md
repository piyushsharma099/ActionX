# ActionX — Authoritative Product & Technical Knowledge Base

Welcome to the authoritative ActionX Platform Knowledge Base. This document provides comprehensive functional, technical, and operational domain knowledge for the ActionX Corporate Action Lifecycle & Operations Platform. It serves as the primary RAG context for Ask AI and system operations.

---

## Section 1: Platform Overview & Architecture

### Functional Overview
ActionX is an institutional-grade Asset Servicing & Corporate Action Operations Platform designed for global custodians, prime brokers, asset managers, and capital markets participants. It automates the complete lifecycle of Corporate Action events—from SWIFT announcement parsing to reference data validation, custody position balance ingestion, bulk entitlement calculation, client election instruction capture, market settlement, Spring Batch bulk processing, multi-custodian cash/stock reconciliation, and Client 360 reference data management.

### Primary Navigation Architecture
Primary application navigation consists of exactly 8 top-level sections:
1. **Dashboard**: Operational control tower, market event overview, real-time KPIs, and pending task alerts.
2. **Events**: Corporate Action lifecycle processing, search page, and 8-tab Event 360 detail view.
3. **Messages**: SWIFT ISO 15022 / ISO 20022 MX, XML, and JSON message repository, split-layout message viewer, and multi-format ingestion modal (`SWIFT`, `XML`, `JSON` via `Manual Upload`, `Kafka`, `SWIFT Gateway`, `Custodian Feed`).
4. **Securities**: Single source of truth Security Master reference data (`ISIN`, `Security ID`, `Ticker`, `Name`, `Issuer`, `Market`, `Currency`, `Status`).
5. **Clients**: Institutional Client Directory & **Client 360** reference master (`Client ID`, `BIC`, `LEI`, `Accounts`, `Positions`, `Events`, `Entitlements`, `Instructions`, `Settlements`, `Reconciliation Breaks`, `Messages`).
6. **Processing**: Operational work queue exception management and **Spring Batch Jobs** control center (`Processing → Batch Jobs`).
7. **Ask AI**: Natural-language ActionX product, workflow, and live operational intelligence assistant powered by RAG product knowledge and MCP live database tools.
8. **Administration**: User accounts, roles, and permission matrix configuration.

---

## Section 2: Institutional Client 360, Securities & Account Domain Architecture

### Security Master (`Securities`)
ActionX Security Master is the golden reference for all financial instruments:
- Attributes: `Security ID` (e.g. `SEC-AAPL-001`), `ISIN` (e.g. `US0378331005`), `Ticker` (e.g. `AAPL`), `Security Name` (`Apple Inc.`), `Issuer`, `Security Type` (`EQUITY`, `BOND`), `Currency`, `Country`, `Market`, `Status` (`ACTIVE`, `INACTIVE`).

### Client & Account Relationship Hierarchy
ActionX structures institutional asset servicing around a strict reference data hierarchy:
- **Client**: Top-level legal entity (`Client ID`, `Legal Name`, `Client Type`, `BIC`, `LEI`, `Country`, `Base Currency`, `Status`).
- **Account**: Client safekeeping (`SAFEKEEPING`), cash (`CASH`), trading (`TRADING`), or settlement (`SETTLEMENT`) accounts (`Account ID`, `Account Number`, `Account Type`, `Currency`, `Custodian BIC`).
- **Position**: Point-in-time custody holdings linked to a specific Account and Security (`Quantity`, `Available Qty`, `Blocked Qty`, `Lent Qty`, `Borrowed Qty`, `Position Date`, `Currency`).
- **Corporate Action Event**: Market lifecycle event linked to a Security master record.
- **Entitlement**: Calculated gross/tax/net entitlement for a Client Account's eligible position on Record Date.

### Client 360 Operational Tabs
Clicking any Client record opens the **Client 360** view featuring 10 operational tabs:
1. **Overview**: Core attributes, BIC/LEI, contact info, and operational summary metrics.
2. **Accounts**: List of linked safekeeping, cash, trading, and settlement accounts.
3. **Positions**: Real-time & snapshot position balances by security and account.
4. **Corporate Actions**: Active corporate action events impacting client holdings.
5. **Entitlements**: Calculated gross cash payouts, tax withholdings, and net amounts.
6. **Instructions**: Client election choices (e.g. `CASH`, `SECU`).
7. **Settlements**: Expected vs actual cash/stock payout records.
8. **Reconciliation**: Open position/cash breaks and discrepancy audit logs.
9. **Messages**: Linked SWIFT MT564/MT565/MT566, XML, and JSON messages with embedded split viewer.
10. **Audit History**: Immutable audit log of all client mutations.

---

## Section 3: SWIFT Message Validation & Lifecycle Pipeline

### Ingestion Pipeline Stages
Inbound SWIFT messages pass through a 4-stage automated validation pipeline:
1. **Stage 1: Syntax & Format Parsing**: Validates FIN structure (`:16R:`, `:16S:`, `:20C:`, `:23G:`, `:22F:`). Sets `SYNTAX_ERROR` on parse failure.
2. **Stage 2: Reference Data & Security Master Lookup**: Extracts ISIN from `:35B:` field. Validates against ActionX Security Master. Fails with `SECURITY_VALIDATION_FAILED` if ISIN does not exist.
3. **Stage 3: Duplicate MT564 Idempotency vs Revision Logic**:
   - **Exact Duplicate / Replay**: Rejects message, flags as `DUPLICATE_MESSAGE`, links to Event as `DUPLICATE_MT564`, preserves original accepted message.
   - **Revision / Replacement (`:23G:REPE` or `:23G:REPL`)**: Accepts message as legitimate version update, links as `REVISED_MT564`, updates event parameters.
4. **Stage 4: Event Creation & Domain Publishing**: Automatically creates `CorporateActionEvent` in `PENDING_APPROVAL` status if new, links message, and publishes `swift.message.processed` domain event.

---

## Section 4: Corporate Action Event 8-Tab Architecture

All event management, PDF attachments, RAG document Q&A, position ingestion, calculation, and settlement tracking are embedded in specific Event 360 views across 8 tabs:
1. **Event Summary**: Header attributes, ISIN, issuer, market, key date schedule (`Announcement`, `Ex-Date`, `Record Date`, `Election Deadline`, `Payment Date`), AI Risk Assistant, and status workflow.
2. **Entitlements & Position Management**: Manual position entry (`POST /api/positions`), XML portfolio upload (`POST /api/positions/upload-xml`), and automated gross/tax/net entitlement calculation.
3. **Instructions**: Capture and transmission of client election decisions (`CASH`, `SECU`).
4. **Linked Messages**: Linked MT564, MT565, MT566 messages with version history.
5. **Settlement Executions**: Expected vs actual cash/stock settlement tracking (`PENDING_SETTLEMENT`, `FULLY_SETTLED`).
6. **Reconciliation & Position Breaks**: Track expected vs actual balances. Statuses: `Awaiting Reconcile`, `Reconciled`, `Break Detected`, `In Progress`, `Resolved`.
7. **Notification Templates & AI Document Hub**: Attachment of notification templates, PDF upload to Supabase Storage, AI Client Notice generation, Document RAG Q&A, and 1-Click AI Anomaly Auditor.
8. **Audit History**: Immutable audit log of all field modifications.

---

## Section 5: Hybrid Real-Time & Bulk Processing Architecture

### Spring Batch Processing Jobs (`Processing → Batch Jobs`)
- **Entitlement Calculation Job (`EntitlementCalculationJob`)**: Batch calculation of gross, withholding tax (default 30%), and net cash entitlements in 50-item transactional chunks using `BigDecimal` arithmetic.
- **Daily Reconciliation Job (`DailyReconciliationJob`)**: Scans EOD expected vs actual settlements, generates position breaks, and updates break status.
- **Deadline Monitoring Job (`DeadlineMonitoringJob`)**: Evaluates upcoming election/payment deadlines within 3 days and creates work queue warning items.
- **Elasticsearch Re-index Job (`ElasticsearchReindexJob`)**: Idempotent bulk re-indexing of PostgreSQL events into Elasticsearch index in 100-item chunks.

---

## Section 6: Ask AI & MCP Tools Reference

ActionX Ask AI provides natural language operational assistance empowered by RAG and 17 MCP tools with Spring Security RBAC enforcement:
- `search_clients(query)` — Search institutional clients by ID, Name, BIC, LEI.
- `get_client(identifier)` — Retrieve client profile by UUID, Client ID, or BIC.
- `get_client_accounts(clientRef)` — Get accounts belonging to a client.
- `get_client_positions(clientRef)` — Get custody positions belonging to a client.
- `search_accounts(query)` — Search safekeeping/cash accounts.
- `get_account_positions(accountRef)` — Get holdings for a specific account.
- `search_positions(query)` — Search position holdings across securities.
- `search_securities(query)` — Search Security Master instruments by ISIN, Ticker, Name.
- `get_security(identifier)` — Get security master record.
- `get_security_corporate_actions(identifier)` — Get corporate action events for a security.
- `search_events(query)` — Search corporate action events.
- `get_event(eventRefOrId)` — Get event details by reference or UUID.
- `get_event_messages(eventRef)` — Get messages linked to an event.
- `get_event_entitlements(eventRefOrId)` — Get entitlements calculated for an event.
- `get_event_instructions(eventRefOrId)` — Get election instructions for an event.
- `get_event_settlements(eventRefOrId)` — Get settlement records for an event.
- `get_event_reconciliation(eventRefOrId)` — Get reconciliation breaks for an event.
- `search_messages(query)` — Search SWIFT/XML/JSON messages.
- `get_message(identifier)` — Get message details by reference.

---

## Section 7: Step-by-Step Product Operational Procedures

### How to Add / Register Securities in ActionX
1. Navigate to the **Securities** section from the primary sidebar menu (`/securities`).
2. Click the **+ Register Security** button at the top right of the page header.
3. Fill in the required security reference data fields:
   - **ISIN** (12-character alphanumeric code, e.g., `US0378331005`).
   - **Security ID** (Unique internal reference, e.g., `SEC-AAPL-001`).
   - **Ticker Symbol** (e.g., `AAPL`).
   - **Security Name** (e.g., `Apple Inc.`).
   - **Security Type** (`EQUITY`, `BOND`, `MUTUAL_FUND`).
   - **Issuer Name** (e.g., `Apple Inc.`).
   - **Market & Country** (e.g., `US`).
   - **Currency** (e.g., `USD`).
4. Click **Register Security**.
5. The security master record is stored in PostgreSQL and immediately available for MT564 SWIFT message validation and position linking.
6. Required User Permission: `SECURITY_CREATE` or `ADMIN` / `CA_OPERATOR` role.

### How to Add / Register Institutional Clients in ActionX
1. Navigate to the **Clients** section from the primary sidebar menu (`/clients`).
2. Click the **+ Add Client** button at the top right of the page header.
3. Fill in the client profile fields:
   - **Client ID** (Unique identifier, e.g., `CLI-NEXUS-005`).
   - **Legal Name** (e.g., `Nexus Prime Capital`).
   - **Client Type** (`ASSET_MANAGER`, `INSTITUTIONAL`, `HEDGE_FUND`, `BROKER_DEALER`, `RETAIL`).
   - **BIC Code** & **LEI Code** (e.g., `NEXUS33`).
   - **Country** & **Base Currency** (e.g., `US`, `USD`).
   - **Contact Information** (email or phone).
4. Click **Create Client**.
5. The client record is saved and can be inspected via the 10-tab **Client 360** view.
6. Required User Permission: `CLIENT_EDIT` or `ADMIN` / `CA_OPERATOR` role.

### How to Ingest SWIFT / XML / JSON Market Messages
1. Navigate to the **Messages** section (`/messages`).
2. Click **⚡ Ingest Message** button.
3. Select the message format: `SWIFT` (ISO 15022 FIN), `XML` (ISO 20022 MX), or `JSON`.
4. Select the ingestion source channel: `Manual Upload`, `Kafka`, `SWIFT Gateway`, or `Custodian Feed`.
5. Optionally click **⚡ Load Sample Template** to load a valid MT564 notice payload.
6. Click **Ingest & Validate Message**.
7. ActionX parses FIN fields, computes a SHA-256 fingerprint, validates ISIN against Security Master, performs MT564 duplicate detection vs revision check, creates a Corporate Action Event if new, and publishes an outbox event.

---

## Section 8: Database Management & SQL Commands

To execute or reset reference data in Supabase SQL Editor:

```sql
-- ----------------------------------------------------------------------------
-- INSERT SECURITIES MASTER DATA (4 Securities)
-- ----------------------------------------------------------------------------
INSERT INTO securities (id, version, security_id, isin, ticker, security_name, issuer, security_type, currency, country, market, status, created_at, updated_at)
VALUES 
  ('a1111111-1111-1111-1111-111111111111', 0, 'SEC-AAPL-001', 'US0378331005', 'AAPL', 'Apple Inc.', 'Apple Inc.', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW()),
  ('b2222222-2222-2222-2222-222222222222', 0, 'SEC-MSFT-002', 'US5949181045', 'MSFT', 'Microsoft Corporation', 'Microsoft Corporation', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW()),
  ('c3333333-3333-3333-3333-333333333333', 0, 'SEC-AMZN-003', 'US0231351067', 'AMZN', 'Amazon.com Inc.', 'Amazon.com Inc.', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW()),
  ('d4444444-4444-4444-4444-444444444444', 0, 'SEC-TSLA-004', 'US88160R1014', 'TSLA', 'Tesla Inc.', 'Tesla Inc.', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW())
ON CONFLICT (isin) DO NOTHING;

-- ----------------------------------------------------------------------------
-- INSERT CLIENTS & ACCOUNTS DATA (4 Clients, 5 Accounts)
-- ----------------------------------------------------------------------------
INSERT INTO clients (id, version, created_at, updated_at, client_id, name, client_type, bic, lei, country, base_currency, status, contact_information)
VALUES
  ('40000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'CLI-ABC-001', 'ABC Asset Management', 'ASSET_MANAGER', 'ABCAUS33', '5493001KJ957B9582M12', 'US', 'USD', 'ACTIVE', '{"email":"ops@abcasset.com"}'),
  ('40000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'CLI-ALPHA-002', 'Global Alpha Hedge Fund', 'HEDGE_FUND', 'ALPHAUS33', '5493001ALPHAFUNDLEI9', 'US', 'USD', 'ACTIVE', '{"email":"trade@globalalpha.com"}'),
  ('40000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'CLI-APEX-003', 'Apex Sovereign Wealth Fund', 'INSTITUTIONAL', 'APEXUS33', '5493001APEXSOVEREIGN8', 'US', 'USD', 'ACTIVE', '{"email":"custody@apexsovereign.org"}'),
  ('40000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'CLI-BEACON-004', 'Beacon Prime Brokerage Services', 'BROKER_DEALER', 'BEACUS33', '5493001BEACONPRIMEBROK', 'US', 'USD', 'ACTIVE', '{"email":"settlements@beaconprime.com"}')
ON CONFLICT (client_id) DO NOTHING;

INSERT INTO accounts (id, version, created_at, updated_at, account_id, client_id, client_ref, account_type, account_number, currency, custodian_id, status)
VALUES
  ('50000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'SAFE-001', '40000000-0000-0000-0000-000000000001', 'CLI-ABC-001', 'SAFEKEEPING', 'ACC-SAFE-101', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'CASH-001', '40000000-0000-0000-0000-000000000001', 'CLI-ABC-001', 'CASH', 'ACC-CASH-201', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'SAFE-ALPHA-99', '40000000-0000-0000-0000-000000000002', 'CLI-ALPHA-002', 'SAFEKEEPING', 'ACC-ALPHA-909', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'SAFE-APEX-101', '40000000-0000-0000-0000-000000000003', 'CLI-APEX-003', 'SAFEKEEPING', 'ACC-APEX-303', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000005', 0, NOW(), NOW(), 'SAFE-BEACON-202', '40000000-0000-0000-0000-000000000004', 'CLI-BEACON-004', 'SAFEKEEPING', 'ACC-BEACON-404', 'USD', 'BNYMUS33', 'ACTIVE')
ON CONFLICT (account_id) DO NOTHING;

-- ----------------------------------------------------------------------------
-- INSERT POSITIONS DATA (8 Positions across 4 Clients and 4 Securities)
-- ----------------------------------------------------------------------------
INSERT INTO positions (id, version, created_at, updated_at, account, isin, eligible_quantity, position_date, source, account_id, client_id, client_ref, security_id, quantity, available_quantity, currency)
VALUES
  ('60000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'SAFE-001', 'US0378331005', 10000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000001', 'CLI-ABC-001', 'a1111111-1111-1111-1111-111111111111', 10000.0000, 10000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'SAFE-001', 'US5949181045', 5000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000001', 'CLI-ABC-001', 'b2222222-2222-2222-2222-222222222222', 5000.0000, 5000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'SAFE-ALPHA-99', 'US0378331005', 5000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000003', '40000000-0000-0000-0000-000000000002', 'CLI-ALPHA-002', 'a1111111-1111-1111-1111-111111111111', 5000.0000, 5000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'SAFE-ALPHA-99', 'US88160R1014', 12000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000003', '40000000-0000-0000-0000-000000000002', 'CLI-ALPHA-002', 'd4444444-4444-4444-4444-444444444444', 12000.0000, 12000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000005', 0, NOW(), NOW(), 'SAFE-APEX-101', 'US5949181045', 25000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000004', '40000000-0000-0000-0000-000000000003', 'CLI-APEX-003', 'b2222222-2222-2222-2222-222222222222', 25000.0000, 25000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000006', 0, NOW(), NOW(), 'SAFE-APEX-101', 'US0231351067', 8000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000004', '40000000-0000-0000-0000-000000000003', 'CLI-APEX-003', 'c3333333-3333-3333-3333-333333333333', 8000.0000, 8000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000007', 0, NOW(), NOW(), 'SAFE-BEACON-202', 'US0231351067', 15000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000005', '40000000-0000-0000-0000-000000000004', 'CLI-BEACON-004', 'c3333333-3333-3333-3333-333333333333', 15000.0000, 15000.0000, 'USD'),
  ('60000000-0000-0000-0000-000000000008', 0, NOW(), NOW(), 'SAFE-BEACON-202', 'US0378331005', 20000.0000, '2026-08-12', 'POSITION_SNAPSHOT', '50000000-0000-0000-0000-000000000005', '40000000-0000-0000-0000-000000000004', 'CLI-BEACON-004', 'a1111111-1111-1111-1111-111111111111', 20000.0000, 20000.0000, 'USD')
ON CONFLICT DO NOTHING;
```
