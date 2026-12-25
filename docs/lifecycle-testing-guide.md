# ActionX — Corporate Action Operational Lifecycle Testing Guide

This guide provides step-by-step operational procedures for validating the end-to-end processing lifecycle of a Corporate Action Event in ActionX—from SWIFT ingestion and position XML upload to entitlement calculation, notification drafting, and Ask AI operational queries.

---

## 📁 Pre-requisite Sample Files Directory

All sample files required for testing are available in the repository at:
`d:/ActionX/sample-data/`

- 📄 `sample-data/swift/MT564_Dividend_Notice.swift` — ISO 15022 Corporate Action Announcement payload
- 📄 `sample-data/swift/MT565_Election_Instruction.swift` — ISO 15022 Instruction payload
- 📄 `sample-data/swift/MT566_Payment_Confirmation.swift` — ISO 15022 Confirmation payload
- 📄 `sample-data/positions/positions_portfolio_sample.xml` — Portfolio Position XML Document

---

## 🚀 Step 1: Database Initialization (Supabase PostgreSQL)

1. Open your **Supabase Dashboard** $\rightarrow$ **SQL Editor**.
2. Copy the entire contents of **[supabase_schema.sql](file:///d:/ActionX/supabase_schema.sql)**.
3. Paste into the SQL Editor and click **Run**.
4. Verify that all 20+ tables (`corporate_action_events`, `positions`, `entitlements`, `reconciliation_breaks`, `notification_templates`, `ai_requests`, `document_metadata`) are created with Row Level Security (RLS) policies enabled.

---

## ⚡ Step 2: System Launch

### 1. Launch Backend Server
```powershell
cd backend
mvn spring-boot:run
```
*Backend initializes on `http://localhost:8080`.*

### 2. Launch Frontend Web App
```powershell
cd frontend
npm start
```
*Access ActionX in browser at `http://localhost:4200`.*

---

## 🔄 Step 3: End-to-End Operational Lifecycle Walkthrough

### Phase 1: Ingest SWIFT Announcement (MT564)
1. In ActionX navigation, click **SWIFT Messages**.
2. Click **+ Ingest Raw SWIFT Message**.
3. Copy contents from `sample-data/swift/MT564_Dividend_Notice.swift` and paste into the raw message box.
4. Click **Parse & Validate Message**.
5. **Verification**: A new Corporate Action Event `AX-DV-2026-001` is created in state `PENDING_APPROVAL`.

---

### Phase 2: Approve Corporate Action Event
1. Click **Events** in top navigation.
2. Click on Event **AX-DV-2026-001**.
3. Click **Approve Event**.
4. **Verification**: Status transitions to `APPROVED`.

---

### Phase 3: Ingest Custody Positions (XML & Manual)
1. Inside Event **AX-DV-2026-001**, navigate to **Tab 2: Entitlements & Positions**.
2. Click **📤 Upload Position XML**.
3. Select file `sample-data/positions/positions_portfolio_sample.xml` (or paste raw XML) and click **Ingest Position XML**.
4. Click **+ Add Position Manually** to add account `ACC-MANUAL-99` with `5000` shares.
5. **Verification**: Active Portfolio Positions table displays accounts `ACC-CUSTODY-101` (10,000 shares), `ACC-PRIME-202` (25,000 shares), `ACC-INST-303` (50,000 shares) with provenance `XML_UPLOAD` / `MANUAL`.

---

### Phase 4: Compute Entitlements & Tax Withholding
1. In **Tab 2: Entitlements & Positions**, click **Calculate Entitlements**.
2. **Verification**: System computes:
   - Gross Entitlement = `Eligible Qty * $0.25`
   - Withholding Tax = `30%`
   - Net Entitlement = `70% Net Payout`
   - Records saved in `entitlements` table.

---

### Phase 5: Event Notification Template & AI Draft Notice
1. In Event Details, navigate to **Tab 7: Notification Templates & AI Hub**.
2. Click **Upload PDF Template** to upload a prospectus PDF or click **Attach / Change Template**.
3. Select template version `v1.0` and click **Attach Template**.
4. Click **✨ Generate Client Notice with AI**.
5. **Verification**: Gemini AI generates a client notice memorandum in `DRAFT` status using event terms and computed entitlement figures.
6. Click **Approve Notification Draft**.

---

### Phase 6: Document AI RAG Q&A & Discrepancy Auditor
1. In **Tab 7: Notification Templates & AI Hub**:
   - Type a question in **💬 Document RAG Q&A Assistant** (e.g., *"What is the tax withholding rate?"*) and click **Ask Gemini AI**.
   - Click **🔍 Run AI Anomaly Audit** to cross-reference document text against event metadata.

---

### Phase 7: Multi-Custodian Reconciliation
1. Navigate to **Tab 6: Reconciliation**.
2. **Verification**: Reconciliation metrics (`Expected Balance`, `Actual Custodian Cash`, `Difference`, `Status: Reconciled` / `Awaiting Reconcile`) calculate dynamically directly from database entities.

---

### Phase 8: Operational Audit History
1. Navigate to **Tab 8: Complete Audit History**.
2. Click **Refresh Audit Log**.
3. **Verification**: Field-level mutation logs and operational actions (`EVENT_CREATED`, `POSITIONS_XML_INGESTED`, `TEMPLATE_ATTACHED`) display with exact timestamps.

---

### Phase 9: Ask AI Enterprise Knowledge Hub
1. Click **Ask AI** in primary navigation.
2. Ask functional questions (e.g. *"How does MT564 processing work?"*) or live data queries (e.g. *"Where is event AX-DV-2026-001?"*).
3. **Verification**: Returns grounded answers with source chips (`ActionX Product Knowledge Base`, `Live ActionX Event Data`) rendered in clean, high-contrast formatting without raw asterisks.
