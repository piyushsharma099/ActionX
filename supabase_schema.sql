-- ============================================================================
-- ActionX Enterprise Platform — Unified Supabase Database Schema (supabase_schema.sql)
-- 
-- Authoritative single SQL migration script for Supabase PostgreSQL database.
-- Fully idempotent (can be repeatedly executed in Supabase SQL Editor).
-- Includes: Core domain tables, Security Master, Clients, Parties, Accounts,
--           Positions, Event Lifecycle, Entitlements, Instructions, Settlements,
--           Reconciliation Breaks, Spring Batch, RLS Policies, RBAC, and seed data.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. SECURITY & RBAC TABLES
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS permissions (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    username VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(160),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- ----------------------------------------------------------------------------
-- 2. SECURITIES (SECURITY MASTER) REFERENCE DATA
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS securities (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    security_id VARCHAR(120),
    isin VARCHAR(32) NOT NULL UNIQUE,
    ticker VARCHAR(32),
    security_name VARCHAR(255) NOT NULL,
    issuer VARCHAR(255),
    security_type VARCHAR(80) NOT NULL,
    currency VARCHAR(8) NOT NULL,
    country VARCHAR(32) NOT NULL,
    market VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

ALTER TABLE securities ADD COLUMN IF NOT EXISTS version BIGINT DEFAULT 0;
ALTER TABLE securities ADD COLUMN IF NOT EXISTS security_id VARCHAR(120);
ALTER TABLE securities ADD COLUMN IF NOT EXISTS ticker VARCHAR(32);
ALTER TABLE securities ADD COLUMN IF NOT EXISTS status VARCHAR(32) DEFAULT 'ACTIVE';
ALTER TABLE securities ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW();
ALTER TABLE securities ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW();

UPDATE securities SET security_id = 'SEC-' || isin WHERE security_id IS NULL OR security_id = '';
UPDATE securities SET created_at = NOW() WHERE created_at IS NULL;
UPDATE securities SET updated_at = NOW() WHERE updated_at IS NULL;
UPDATE securities SET status = 'ACTIVE' WHERE status IS NULL OR status = '';
UPDATE securities SET version = 0 WHERE version IS NULL;

DO $$ 
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'securities_security_id_key') THEN
        ALTER TABLE securities ADD CONSTRAINT securities_security_id_key UNIQUE (security_id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_securities_isin ON securities(isin);
CREATE INDEX IF NOT EXISTS idx_securities_security_id ON securities(security_id);
CREATE INDEX IF NOT EXISTS idx_securities_ticker ON securities(ticker);
CREATE INDEX IF NOT EXISTS idx_securities_status ON securities(status);

-- ----------------------------------------------------------------------------
-- 3. CLIENTS, PARTIES & ACCOUNTS DOMAIN
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS clients (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    client_id VARCHAR(120) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    client_type VARCHAR(80) NOT NULL,
    bic VARCHAR(32),
    lei VARCHAR(64),
    country VARCHAR(32) NOT NULL,
    base_currency VARCHAR(8) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    contact_information TEXT
);

CREATE INDEX IF NOT EXISTS idx_clients_client_id ON clients(client_id);
CREATE INDEX IF NOT EXISTS idx_clients_bic ON clients(bic);
CREATE INDEX IF NOT EXISTS idx_clients_status ON clients(status);

CREATE TABLE IF NOT EXISTS parties (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    bic VARCHAR(32),
    lei VARCHAR(64),
    name VARCHAR(255) NOT NULL,
    country VARCHAR(32) NOT NULL,
    party_type VARCHAR(80) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX IF NOT EXISTS idx_parties_bic ON parties(bic);

CREATE TABLE IF NOT EXISTS accounts (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    account_id VARCHAR(120) NOT NULL UNIQUE,
    client_id UUID REFERENCES clients(id) ON DELETE CASCADE,
    client_ref VARCHAR(120),
    account_type VARCHAR(80) NOT NULL,
    account_number VARCHAR(120) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'USD',
    custodian_id VARCHAR(120),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX IF NOT EXISTS idx_accounts_account_id ON accounts(account_id);
CREATE INDEX IF NOT EXISTS idx_accounts_client_id ON accounts(client_id);

-- ----------------------------------------------------------------------------
-- 4. CORPORATE ACTION EVENTS & DETAILS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS corporate_action_events (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    event_ref VARCHAR(120) NOT NULL UNIQUE,
    message_ref VARCHAR(120),
    security_id VARCHAR(120),
    isin VARCHAR(32),
    security_name VARCHAR(255),
    issuer VARCHAR(255),
    market VARCHAR(32),
    country VARCHAR(32),
    currency VARCHAR(8),
    action_type VARCHAR(20),
    corporate_action_type VARCHAR(60),
    status VARCHAR(60),
    priority VARCHAR(20),
    announcement_date DATE,
    ex_date DATE,
    record_date DATE,
    election_deadline DATE,
    payment_date DATE,
    settlement_date DATE,
    event_id BIGINT
);

CREATE TABLE IF NOT EXISTS corporate_action_event_dates (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES corporate_action_events(id) ON DELETE CASCADE,
    date_type VARCHAR(60) NOT NULL,
    date_value DATE NOT NULL,
    source_message_ref VARCHAR(120)
);

CREATE TABLE IF NOT EXISTS corporate_action_options (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES corporate_action_events(id) ON DELETE CASCADE,
    option_code VARCHAR(80) NOT NULL,
    option_label VARCHAR(160) NOT NULL,
    cash_rate NUMERIC(19,4),
    stock_rate NUMERIC(19,6),
    currency VARCHAR(8),
    default_option BOOLEAN NOT NULL DEFAULT FALSE
);

-- ----------------------------------------------------------------------------
-- 5. SWIFT MESSAGES & VALIDATION
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS swift_messages (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    message_ref VARCHAR(160) NOT NULL UNIQUE,
    event_ref VARCHAR(120),
    message_type VARCHAR(20),
    sender VARCHAR(80),
    receiver VARCHAR(80),
    processing_status VARCHAR(60),
    validation_status VARCHAR(60),
    message_date TIMESTAMP WITH TIME ZONE,
    swift_reference VARCHAR(160),
    correlation_id VARCHAR(120),
    raw_message TEXT,
    validation_errors TEXT,
    source VARCHAR(80) DEFAULT 'Manual Upload',
    format VARCHAR(40) DEFAULT 'SWIFT',
    seme VARCHAR(160),
    corp_ref VARCHAR(160),
    isin VARCHAR(32),
    security_id VARCHAR(120),
    original_message_id VARCHAR(160),
    original_seme VARCHAR(160)
);

ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS source VARCHAR(80) DEFAULT 'Manual Upload';
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS format VARCHAR(40) DEFAULT 'SWIFT';
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS seme VARCHAR(160);
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS corp_ref VARCHAR(160);
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS isin VARCHAR(32);
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS security_id VARCHAR(120);
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS original_message_id VARCHAR(160);
ALTER TABLE swift_messages ADD COLUMN IF NOT EXISTS original_seme VARCHAR(160);

CREATE TABLE IF NOT EXISTS message_references (
    id UUID PRIMARY KEY,
    message_id UUID NOT NULL REFERENCES swift_messages(id) ON DELETE CASCADE,
    reference_type VARCHAR(20) NOT NULL,
    reference_value VARCHAR(160) NOT NULL
);

CREATE TABLE IF NOT EXISTS message_validations (
    id UUID PRIMARY KEY,
    message_id UUID NOT NULL REFERENCES swift_messages(id) ON DELETE CASCADE,
    validation_type VARCHAR(60) NOT NULL,
    status VARCHAR(40) NOT NULL,
    detail TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS event_message_links (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES corporate_action_events(id) ON DELETE CASCADE,
    message_id UUID NOT NULL REFERENCES swift_messages(id) ON DELETE CASCADE,
    link_type VARCHAR(80) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

ALTER TABLE event_message_links ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW();

CREATE UNIQUE INDEX IF NOT EXISTS idx_unique_accepted_mt564_per_event 
ON event_message_links(event_id) 
WHERE link_type = 'ACCEPTED_MT564';

CREATE INDEX IF NOT EXISTS idx_event_message_links_event_id ON event_message_links(event_id);
CREATE INDEX IF NOT EXISTS idx_event_message_links_message_id ON event_message_links(message_id);

-- ----------------------------------------------------------------------------
-- 6. POSITIONS, ENTITLEMENTS, INSTRUCTIONS & SETTLEMENTS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS positions (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    account VARCHAR(120) NOT NULL,
    isin VARCHAR(32) NOT NULL,
    eligible_quantity NUMERIC(19,4) NOT NULL,
    position_date DATE NOT NULL,
    source VARCHAR(80) DEFAULT 'MANUAL',
    account_id UUID REFERENCES accounts(id),
    client_id UUID REFERENCES clients(id),
    client_ref VARCHAR(120),
    security_id UUID REFERENCES securities(id),
    quantity NUMERIC(19,4) DEFAULT 0,
    available_quantity NUMERIC(19,4) DEFAULT 0,
    blocked_quantity NUMERIC(19,4) DEFAULT 0,
    lent_quantity NUMERIC(19,4) DEFAULT 0,
    borrowed_quantity NUMERIC(19,4) DEFAULT 0,
    settled_quantity NUMERIC(19,4) DEFAULT 0,
    unsettled_quantity NUMERIC(19,4) DEFAULT 0,
    currency VARCHAR(8) DEFAULT 'USD'
);

ALTER TABLE positions ADD COLUMN IF NOT EXISTS account_id UUID REFERENCES accounts(id);
ALTER TABLE positions ADD COLUMN IF NOT EXISTS client_id UUID REFERENCES clients(id);
ALTER TABLE positions ADD COLUMN IF NOT EXISTS client_ref VARCHAR(120);
ALTER TABLE positions ADD COLUMN IF NOT EXISTS security_id UUID REFERENCES securities(id);
ALTER TABLE positions ADD COLUMN IF NOT EXISTS quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS available_quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS blocked_quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS lent_quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS borrowed_quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS settled_quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS unsettled_quantity NUMERIC(19,4) DEFAULT 0;
ALTER TABLE positions ADD COLUMN IF NOT EXISTS currency VARCHAR(8) DEFAULT 'USD';

CREATE TABLE IF NOT EXISTS entitlements (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    event_id UUID NOT NULL REFERENCES corporate_action_events(id),
    event_ref VARCHAR(120),
    account VARCHAR(120) NOT NULL,
    isin VARCHAR(32) NOT NULL,
    gross_cash_amount NUMERIC(19,4),
    tax_deducted NUMERIC(19,4),
    net_cash_amount NUMERIC(19,4),
    currency VARCHAR(8),
    status VARCHAR(60),
    created_by VARCHAR(120),
    approved_by VARCHAR(120),
    approved_at TIMESTAMP WITH TIME ZONE,
    client_id UUID REFERENCES clients(id),
    client_ref VARCHAR(120),
    account_id UUID REFERENCES accounts(id),
    security_id UUID REFERENCES securities(id),
    position_id UUID REFERENCES positions(id),
    eligible_quantity NUMERIC(19,4),
    rate NUMERIC(19,6)
);

ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS client_id UUID REFERENCES clients(id);
ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS client_ref VARCHAR(120);
ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS account_id UUID REFERENCES accounts(id);
ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS security_id UUID REFERENCES securities(id);
ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS position_id UUID REFERENCES positions(id);
ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS eligible_quantity NUMERIC(19,4);
ALTER TABLE entitlements ADD COLUMN IF NOT EXISTS rate NUMERIC(19,6);

CREATE TABLE IF NOT EXISTS instructions (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    event_id UUID NOT NULL REFERENCES corporate_action_events(id),
    event_ref VARCHAR(120),
    account VARCHAR(120) NOT NULL,
    isin VARCHAR(32) NOT NULL,
    option_code VARCHAR(80) NOT NULL,
    quantity NUMERIC(19,4) NOT NULL,
    status VARCHAR(60),
    created_by VARCHAR(120),
    submitted_at TIMESTAMP WITH TIME ZONE,
    client_id UUID REFERENCES clients(id),
    client_ref VARCHAR(120),
    account_id UUID REFERENCES accounts(id),
    deadline DATE
);

ALTER TABLE instructions ADD COLUMN IF NOT EXISTS client_id UUID REFERENCES clients(id);
ALTER TABLE instructions ADD COLUMN IF NOT EXISTS client_ref VARCHAR(120);
ALTER TABLE instructions ADD COLUMN IF NOT EXISTS account_id UUID REFERENCES accounts(id);
ALTER TABLE instructions ADD COLUMN IF NOT EXISTS deadline DATE;

CREATE TABLE IF NOT EXISTS settlements (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    entitlement_id UUID REFERENCES entitlements(id),
    event_id UUID NOT NULL REFERENCES corporate_action_events(id),
    account VARCHAR(120) NOT NULL,
    isin VARCHAR(32) NOT NULL,
    cash_amount NUMERIC(19,4),
    currency VARCHAR(8),
    settlement_date DATE,
    status VARCHAR(60),
    created_by VARCHAR(120),
    approved_by VARCHAR(120),
    approved_at TIMESTAMP WITH TIME ZONE,
    client_id UUID REFERENCES clients(id),
    client_ref VARCHAR(120),
    account_id UUID REFERENCES accounts(id),
    security_id UUID REFERENCES securities(id),
    expected_amount NUMERIC(19,4),
    actual_amount NUMERIC(19,4)
);

ALTER TABLE settlements ADD COLUMN IF NOT EXISTS client_id UUID REFERENCES clients(id);
ALTER TABLE settlements ADD COLUMN IF NOT EXISTS client_ref VARCHAR(120);
ALTER TABLE settlements ADD COLUMN IF NOT EXISTS account_id UUID REFERENCES accounts(id);
ALTER TABLE settlements ADD COLUMN IF NOT EXISTS security_id UUID REFERENCES securities(id);
ALTER TABLE settlements ADD COLUMN IF NOT EXISTS expected_amount NUMERIC(19,4);
ALTER TABLE settlements ADD COLUMN IF NOT EXISTS actual_amount NUMERIC(19,4);

CREATE TABLE IF NOT EXISTS reconciliation_breaks (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    break_ref VARCHAR(120) NOT NULL UNIQUE,
    event_ref VARCHAR(120),
    account VARCHAR(120),
    isin VARCHAR(32),
    break_type VARCHAR(80),
    severity VARCHAR(20),
    expected_value NUMERIC(19,4),
    actual_value NUMERIC(19,4),
    difference NUMERIC(19,4),
    status VARCHAR(40),
    assigned_user VARCHAR(120),
    resolution_notes TEXT,
    resolved_at TIMESTAMP WITH TIME ZONE,
    event_id UUID REFERENCES corporate_action_events(id),
    client_id UUID REFERENCES clients(id),
    client_ref VARCHAR(120),
    account_id UUID REFERENCES accounts(id)
);

ALTER TABLE reconciliation_breaks ADD COLUMN IF NOT EXISTS event_id UUID REFERENCES corporate_action_events(id);
ALTER TABLE reconciliation_breaks ADD COLUMN IF NOT EXISTS client_id UUID REFERENCES clients(id);
ALTER TABLE reconciliation_breaks ADD COLUMN IF NOT EXISTS client_ref VARCHAR(120);
ALTER TABLE reconciliation_breaks ADD COLUMN IF NOT EXISTS account_id UUID REFERENCES accounts(id);

-- ----------------------------------------------------------------------------
-- 7. WORK QUEUE & AUDIT TRAIL
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS work_queue_items (
    id UUID PRIMARY KEY,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    item_ref VARCHAR(120) NOT NULL UNIQUE,
    entity_type VARCHAR(60),
    entity_id VARCHAR(120),
    task_type VARCHAR(80) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(40) NOT NULL,
    assigned_to VARCHAR(120),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    due_date TIMESTAMP WITH TIME ZONE,
    client_id UUID REFERENCES clients(id)
);

ALTER TABLE work_queue_items ADD COLUMN IF NOT EXISTS client_id UUID REFERENCES clients(id);

CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    user_id VARCHAR(120),
    action VARCHAR(120) NOT NULL,
    entity_name VARCHAR(120),
    entity_id VARCHAR(120),
    correlation_id VARCHAR(120),
    details TEXT
);

-- ----------------------------------------------------------------------------
-- 8. SPRING BATCH FRAMEWORK TABLES
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS BATCH_JOB_INSTANCE  (
    JOB_INSTANCE_ID BIGINT  NOT NULL PRIMARY KEY ,
    VERSION BIGINT ,
    JOB_NAME VARCHAR(100) NOT NULL,
    JOB_KEY VARCHAR(32) NOT NULL,
    constraint JOB_INST_UN unique (JOB_NAME, JOB_KEY)
) ;

CREATE TABLE IF NOT EXISTS BATCH_JOB_EXECUTION  (
    JOB_EXECUTION_ID BIGINT  NOT NULL PRIMARY KEY ,
    VERSION BIGINT  ,
    JOB_INSTANCE_ID BIGINT NOT NULL,
    CREATE_TIME TIMESTAMP WITH TIME ZONE NOT NULL,
    START_TIME TIMESTAMP WITH TIME ZONE DEFAULT NULL ,
    END_TIME TIMESTAMP WITH TIME ZONE DEFAULT NULL ,
    STATUS VARCHAR(10) ,
    EXIT_CODE VARCHAR(2500) ,
    EXIT_MESSAGE VARCHAR(2500) ,
    LAST_UPDATED TIMESTAMP WITH TIME ZONE,
    constraint JOB_INST_EXEC_FK foreign key (JOB_INSTANCE_ID)
    references BATCH_JOB_INSTANCE(JOB_INSTANCE_ID)
) ;

CREATE TABLE IF NOT EXISTS BATCH_JOB_EXECUTION_PARAMS  (
    JOB_EXECUTION_ID BIGINT NOT NULL ,
    PARAMETER_NAME VARCHAR(100) NOT NULL ,
    PARAMETER_TYPE VARCHAR(100) NOT NULL ,
    PARAMETER_VALUE VARCHAR(2500) ,
    IDENTIFYING CHAR(1) NOT NULL ,
    constraint JOB_EXEC_PARAMS_FK foreign key (JOB_EXECUTION_ID)
    references BATCH_JOB_EXECUTION(JOB_EXECUTION_ID)
) ;

CREATE TABLE IF NOT EXISTS BATCH_STEP_EXECUTION  (
    STEP_EXECUTION_ID BIGINT  NOT NULL PRIMARY KEY ,
    VERSION BIGINT NOT NULL,
    STEP_NAME VARCHAR(100) NOT NULL,
    JOB_EXECUTION_ID BIGINT NOT NULL,
    CREATE_TIME TIMESTAMP WITH TIME ZONE NOT NULL,
    START_TIME TIMESTAMP WITH TIME ZONE DEFAULT NULL ,
    END_TIME TIMESTAMP WITH TIME ZONE DEFAULT NULL ,
    STATUS VARCHAR(10) ,
    COMMIT_COUNT BIGINT ,
    READ_COUNT BIGINT ,
    FILTER_COUNT BIGINT ,
    WRITE_COUNT BIGINT ,
    READ_SKIP_COUNT BIGINT ,
    WRITE_SKIP_COUNT BIGINT ,
    PROCESS_SKIP_COUNT BIGINT ,
    ROLLBACK_COUNT BIGINT ,
    EXIT_CODE VARCHAR(2500) ,
    EXIT_MESSAGE VARCHAR(2500) ,
    LAST_UPDATED TIMESTAMP WITH TIME ZONE,
    constraint JOB_EXEC_STEP_FK foreign key (JOB_EXECUTION_ID)
    references BATCH_JOB_EXECUTION(JOB_EXECUTION_ID)
) ;

CREATE TABLE IF NOT EXISTS BATCH_STEP_EXECUTION_CONTEXT  (
    STEP_EXECUTION_ID BIGINT NOT NULL PRIMARY KEY,
    SHORT_CONTEXT VARCHAR(2500) NOT NULL,
    SERIALIZED_CONTEXT TEXT ,
    constraint STEP_EXEC_CTX_FK foreign key (STEP_EXECUTION_ID)
    references BATCH_STEP_EXECUTION(STEP_EXECUTION_ID)
) ;

CREATE TABLE IF NOT EXISTS BATCH_JOB_EXECUTION_CONTEXT  (
    JOB_EXECUTION_ID BIGINT NOT NULL PRIMARY KEY,
    SHORT_CONTEXT VARCHAR(2500) NOT NULL,
    SERIALIZED_CONTEXT TEXT ,
    constraint JOB_EXEC_CTX_FK foreign key (JOB_EXECUTION_ID)
    references BATCH_JOB_EXECUTION(JOB_EXECUTION_ID)
) ;

CREATE SEQUENCE IF NOT EXISTS BATCH_STEP_EXECUTION_SEQ MAXVALUE 9223372036854775807 START 1 MINVALUE 1 CACHE 1;
CREATE SEQUENCE IF NOT EXISTS BATCH_JOB_EXECUTION_SEQ MAXVALUE 9223372036854775807 START 1 MINVALUE 1 CACHE 1;
CREATE SEQUENCE IF NOT EXISTS BATCH_JOB_SEQ MAXVALUE 9223372036854775807 START 1 MINVALUE 1 CACHE 1;

-- ----------------------------------------------------------------------------
-- 9. ROW LEVEL SECURITY & POLICIES
-- ----------------------------------------------------------------------------
ALTER TABLE permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE securities ENABLE ROW LEVEL SECURITY;
ALTER TABLE clients ENABLE ROW LEVEL SECURITY;
ALTER TABLE parties ENABLE ROW LEVEL SECURITY;
ALTER TABLE accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE corporate_action_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE corporate_action_event_dates ENABLE ROW LEVEL SECURITY;
ALTER TABLE corporate_action_options ENABLE ROW LEVEL SECURITY;
ALTER TABLE swift_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE message_references ENABLE ROW LEVEL SECURITY;
ALTER TABLE message_validations ENABLE ROW LEVEL SECURITY;
ALTER TABLE event_message_links ENABLE ROW LEVEL SECURITY;
ALTER TABLE positions ENABLE ROW LEVEL SECURITY;
ALTER TABLE entitlements ENABLE ROW LEVEL SECURITY;
ALTER TABLE instructions ENABLE ROW LEVEL SECURITY;
ALTER TABLE settlements ENABLE ROW LEVEL SECURITY;
ALTER TABLE reconciliation_breaks ENABLE ROW LEVEL SECURITY;
ALTER TABLE work_queue_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

DO $$ 
DECLARE
    tbl TEXT;
BEGIN
    FOR tbl IN 
        SELECT table_name FROM information_schema.tables 
        WHERE table_schema = 'public' 
        AND table_type = 'BASE TABLE'
        AND table_name NOT LIKE 'batch_%'
    LOOP
        IF NOT EXISTS (
            SELECT 1 FROM pg_policies 
            WHERE tablename = tbl AND policyname = 'Enable all access for authenticated users'
        ) THEN
            EXECUTE format('CREATE POLICY "Enable all access for authenticated users" ON %I FOR ALL USING (true) WITH CHECK (true);', tbl);
        END IF;
    END LOOP;
END $$;

-- ----------------------------------------------------------------------------
-- 10. IDEMPOTENT SEED DATA: PERMISSIONS & ROLES
-- ----------------------------------------------------------------------------
INSERT INTO permissions (id, version, created_at, updated_at, name, description)
VALUES 
  ('10000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'EVENT_VIEW', 'View corporate action events'),
  ('10000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'EVENT_CREATE', 'Create corporate action events'),
  ('10000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'EVENT_EDIT', 'Modify corporate action events'),
  ('10000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'EVENT_APPROVE', 'Approve corporate action events'),
  ('10000000-0000-0000-0000-000000000005', 0, NOW(), NOW(), 'MESSAGE_VIEW', 'View SWIFT messages'),
  ('10000000-0000-0000-0000-000000000006', 0, NOW(), NOW(), 'MESSAGE_PROCESS', 'Ingest & process SWIFT messages'),
  ('10000000-0000-0000-0000-000000000007', 0, NOW(), NOW(), 'ENTITLEMENT_VIEW', 'View entitlements'),
  ('10000000-0000-0000-0000-000000000008', 0, NOW(), NOW(), 'ENTITLEMENT_PROCESS', 'Calculate entitlements'),
  ('10000000-0000-0000-0000-000000000009', 0, NOW(), NOW(), 'INSTRUCTION_VIEW', 'View election instructions'),
  ('10000000-0000-0000-0000-000000000010', 0, NOW(), NOW(), 'INSTRUCTION_PROCESS', 'Submit election instructions'),
  ('10000000-0000-0000-0000-000000000011', 0, NOW(), NOW(), 'SETTLEMENT_VIEW', 'View settlements'),
  ('10000000-0000-0000-0000-000000000012', 0, NOW(), NOW(), 'SETTLEMENT_PROCESS', 'Process cash & stock settlements'),
  ('10000000-0000-0000-0000-000000000013', 0, NOW(), NOW(), 'RECON_VIEW', 'View reconciliation breaks'),
  ('10000000-0000-0000-0000-000000000014', 0, NOW(), NOW(), 'RECON_ASSIGN', 'Assign reconciliation breaks'),
  ('10000000-0000-0000-0000-000000000015', 0, NOW(), NOW(), 'RECON_RESOLVE', 'Resolve reconciliation breaks'),
  ('10000000-0000-0000-0000-000000000016', 0, NOW(), NOW(), 'USER_VIEW', 'View user accounts'),
  ('10000000-0000-0000-0000-000000000017', 0, NOW(), NOW(), 'USER_MANAGE', 'Manage user accounts and roles'),
  ('10000000-0000-0000-0000-000000000018', 0, NOW(), NOW(), 'AI_USE', 'Use AI features and MCP tools'),
  ('10000000-0000-0000-0000-000000000019', 0, NOW(), NOW(), 'AI_APPROVE', 'Approve AI generated outputs'),
  ('10000000-0000-0000-0000-000000000020', 0, NOW(), NOW(), 'SECURITY_VIEW', 'View security master reference data'),
  ('10000000-0000-0000-0000-000000000021', 0, NOW(), NOW(), 'SECURITY_CREATE', 'Create security master records'),
  ('10000000-0000-0000-0000-000000000022', 0, NOW(), NOW(), 'SECURITY_EDIT', 'Modify security master records'),
  ('10000000-0000-0000-0000-000000000023', 0, NOW(), NOW(), 'SECURITY_DEACTIVATE', 'Deactivate security master records'),
  ('10000000-0000-0000-0000-000000000024', 0, NOW(), NOW(), 'CLIENT_VIEW', 'View client reference 360 data'),
  ('10000000-0000-0000-0000-000000000025', 0, NOW(), NOW(), 'CLIENT_EDIT', 'Create and modify client records'),
  ('10000000-0000-0000-0000-000000000026', 0, NOW(), NOW(), 'ACCOUNT_VIEW', 'View client safekeeping & cash accounts'),
  ('10000000-0000-0000-0000-000000000027', 0, NOW(), NOW(), 'ACCOUNT_EDIT', 'Manage client accounts'),
  ('10000000-0000-0000-0000-000000000028', 0, NOW(), NOW(), 'POSITION_VIEW', 'View client position holdings')
ON CONFLICT (name) DO NOTHING;

INSERT INTO roles (id, version, created_at, updated_at, name, description)
VALUES 
  ('20000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'ADMIN', 'System Administrator with full access'),
  ('20000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'CA_OPERATOR', 'Corporate Action Operations Specialist'),
  ('20000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'CA_SUPERVISOR', 'Corporate Action Supervisor'),
  ('20000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'SETTLEMENT_OPERATOR', 'Settlement Specialist'),
  ('20000000-0000-0000-0000-000000000005', 0, NOW(), NOW(), 'RECON_OPERATOR', 'Reconciliation Analyst'),
  ('20000000-0000-0000-0000-000000000006', 0, NOW(), NOW(), 'VIEWER', 'Read-Only Observer')
ON CONFLICT (name) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ADMIN'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'CA_OPERATOR' AND p.name IN (
  'EVENT_VIEW', 'EVENT_CREATE', 'EVENT_EDIT', 'MESSAGE_VIEW', 'MESSAGE_PROCESS', 
  'ENTITLEMENT_VIEW', 'ENTITLEMENT_PROCESS', 'INSTRUCTION_VIEW', 'INSTRUCTION_PROCESS', 
  'SECURITY_VIEW', 'SECURITY_CREATE', 'SECURITY_EDIT', 'SECURITY_DEACTIVATE',
  'CLIENT_VIEW', 'CLIENT_EDIT', 'ACCOUNT_VIEW', 'ACCOUNT_EDIT', 'POSITION_VIEW'
)
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'VIEWER' AND p.name IN (
  'EVENT_VIEW', 'MESSAGE_VIEW', 'ENTITLEMENT_VIEW', 'INSTRUCTION_VIEW', 'SETTLEMENT_VIEW', 'RECON_VIEW', 'SECURITY_VIEW', 'CLIENT_VIEW', 'ACCOUNT_VIEW', 'POSITION_VIEW'
)
ON CONFLICT DO NOTHING;

-- ----------------------------------------------------------------------------
-- 11. IDEMPOTENT SEED DATA: SECURITIES, PARTIES, CLIENTS, ACCOUNTS & LIFECYCLE
-- ----------------------------------------------------------------------------
INSERT INTO securities (id, version, security_id, isin, ticker, security_name, issuer, security_type, currency, country, market, status, created_at, updated_at)
VALUES 
  ('a1111111-1111-1111-1111-111111111111', 0, 'SEC-AAPL-001', 'US0378331005', 'AAPL', 'Apple Inc.', 'Apple Inc.', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW()),
  ('b2222222-2222-2222-2222-222222222222', 0, 'SEC-MSFT-002', 'US5949181045', 'MSFT', 'Microsoft Corporation', 'Microsoft Corporation', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW()),
  ('c3333333-3333-3333-3333-333333333333', 0, 'SEC-AMZN-003', 'US0231351067', 'AMZN', 'Amazon.com Inc.', 'Amazon.com Inc.', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW()),
  ('d4444444-4444-4444-4444-444444444444', 0, 'SEC-TSLA-004', 'US88160R1014', 'TSLA', 'Tesla Inc.', 'Tesla Inc.', 'EQUITY', 'USD', 'US', 'US', 'ACTIVE', NOW(), NOW())
ON CONFLICT (isin) DO NOTHING;

INSERT INTO parties (id, version, created_at, updated_at, bic, lei, name, country, party_type, status)
VALUES
  ('30000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'ABCAUS33', '5493001KJ957B9582M12', 'ABC Asset Management', 'US', 'ACCOUNT_OWNER', 'ACTIVE'),
  ('30000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'BNYMUS33', '5493001BNYMELLONCUST1', 'BNY Mellon Custody Services', 'US', 'CUSTODIAN', 'ACTIVE'),
  ('30000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'ALPHAUS33', '5493001ALPHAFUNDLEI9', 'Global Alpha Hedge Fund', 'US', 'ACCOUNT_OWNER', 'ACTIVE'),
  ('30000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'APEXUS33', '5493001APEXSOVEREIGN8', 'Apex Sovereign Wealth Fund', 'US', 'ACCOUNT_OWNER', 'ACTIVE'),
  ('30000000-0000-0000-0000-000000000005', 0, NOW(), NOW(), 'BEACUS33', '5493001BEACONPRIMEBROK', 'Beacon Prime Brokerage Services', 'US', 'BROKER_DEALER', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO clients (id, version, created_at, updated_at, client_id, name, client_type, bic, lei, country, base_currency, status, contact_information)
VALUES
  ('40000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'CLI-ABC-001', 'ABC Asset Management', 'ASSET_MANAGER', 'ABCAUS33', '5493001KJ957B9582M12', 'US', 'USD', 'ACTIVE', '{"email":"ops@abcasset.com","phone":"+1-212-555-0199"}'),
  ('40000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'CLI-ALPHA-002', 'Global Alpha Hedge Fund', 'HEDGE_FUND', 'ALPHAUS33', '5493001ALPHAFUNDLEI9', 'US', 'USD', 'ACTIVE', '{"email":"trade@globalalpha.com","phone":"+1-212-555-0288"}'),
  ('40000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'CLI-APEX-003', 'Apex Sovereign Wealth Fund', 'INSTITUTIONAL', 'APEXUS33', '5493001APEXSOVEREIGN8', 'US', 'USD', 'ACTIVE', '{"email":"custody@apexsovereign.org","phone":"+1-212-555-0377"}'),
  ('40000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'CLI-BEACON-004', 'Beacon Prime Brokerage Services', 'BROKER_DEALER', 'BEACUS33', '5493001BEACONPRIMEBROK', 'US', 'USD', 'ACTIVE', '{"email":"settlements@beaconprime.com","phone":"+1-212-555-0466"}')
ON CONFLICT (client_id) DO NOTHING;

INSERT INTO accounts (id, version, created_at, updated_at, account_id, client_id, client_ref, account_type, account_number, currency, custodian_id, status)
VALUES
  ('50000000-0000-0000-0000-000000000001', 0, NOW(), NOW(), 'SAFE-001', '40000000-0000-0000-0000-000000000001', 'CLI-ABC-001', 'SAFEKEEPING', 'ACC-SAFE-101', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000002', 0, NOW(), NOW(), 'CASH-001', '40000000-0000-0000-0000-000000000001', 'CLI-ABC-001', 'CASH', 'ACC-CASH-201', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000003', 0, NOW(), NOW(), 'SAFE-ALPHA-99', '40000000-0000-0000-0000-000000000002', 'CLI-ALPHA-002', 'SAFEKEEPING', 'ACC-ALPHA-909', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000004', 0, NOW(), NOW(), 'SAFE-APEX-101', '40000000-0000-0000-0000-000000000003', 'CLI-APEX-003', 'SAFEKEEPING', 'ACC-APEX-303', 'USD', 'BNYMUS33', 'ACTIVE'),
  ('50000000-0000-0000-0000-000000000005', 0, NOW(), NOW(), 'SAFE-BEACON-202', '40000000-0000-0000-0000-000000000004', 'CLI-BEACON-004', 'SAFEKEEPING', 'ACC-BEACON-404', 'USD', 'BNYMUS33', 'ACTIVE')
ON CONFLICT (account_id) DO NOTHING;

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
