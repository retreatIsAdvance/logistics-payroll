CREATE TABLE IF NOT EXISTS payee (
    id VARCHAR(255) PRIMARY KEY,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS team (
    id VARCHAR(255) PRIMARY KEY,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS pay_scheme (
    id VARCHAR(255) PRIMARY KEY,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS price_rule (
    id VARCHAR(255) PRIMARY KEY,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS allocation_rule (
    id VARCHAR(255) PRIMARY KEY,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS work_record (
    idempotency_key VARCHAR(255) PRIMARY KEY,
    work_date DATE,
    source_doc_no VARCHAR(255),
    status VARCHAR(255),
    payload CLOB
);

CREATE TABLE IF NOT EXISTS attendance_record (
    idempotency_key VARCHAR(255) PRIMARY KEY,
    payee_id VARCHAR(255),
    date DATE,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS payroll_run (
    id VARCHAR(255) PRIMARY KEY,
    period_type VARCHAR(255),
    period_value VARCHAR(255),
    payload CLOB
);

CREATE TABLE IF NOT EXISTS pay_detail (
    id VARCHAR(255) PRIMARY KEY,
    run_id VARCHAR(255),
    run_version INTEGER,
    payee_id VARCHAR(255),
    source_record_keys_json CLOB,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS payslip (
    id VARCHAR(255) PRIMARY KEY,
    payee_id VARCHAR(255),
    period_type VARCHAR(255),
    period_value VARCHAR(255),
    run_id VARCHAR(255),
    run_version INTEGER,
    payload CLOB
);

CREATE TABLE IF NOT EXISTS payroll_exception (
    id VARCHAR(255) PRIMARY KEY,
    payee_id VARCHAR(255),
    status VARCHAR(255),
    period_type VARCHAR(255),
    period_value VARCHAR(255),
    payload CLOB
);

CREATE TABLE IF NOT EXISTS tax_social_entry (
    id VARCHAR(255) PRIMARY KEY,
    payee_id VARCHAR(255),
    period_type VARCHAR(255),
    period_value VARCHAR(255),
    tax NUMERIC(38, 2),
    social NUMERIC(38, 2)
);

CREATE TABLE IF NOT EXISTS domain_event_outbox (
    id VARCHAR(255) PRIMARY KEY,
    event_name VARCHAR(255),
    event_type VARCHAR(255),
    status VARCHAR(255),
    attempts INTEGER,
    occurred_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE,
    next_attempt_at TIMESTAMP WITH TIME ZONE,
    lease_until TIMESTAMP WITH TIME ZONE,
    sent_at TIMESTAMP WITH TIME ZONE,
    last_error VARCHAR(500),
    payload CLOB
);

CREATE TABLE IF NOT EXISTS processed_domain_event (
    id VARCHAR(255) PRIMARY KEY,
    consumer VARCHAR(255),
    event_id VARCHAR(255),
    processed_at TIMESTAMP WITH TIME ZONE
);
