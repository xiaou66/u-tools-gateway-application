CREATE TABLE IF NOT EXISTS ai_mcp_server (
    id BIGSERIAL PRIMARY KEY,
    key VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    transport VARCHAR(32) NOT NULL,
    endpoint VARCHAR(512),
    config_json TEXT,
    encrypted_credential_json TEXT,
    risk_level VARCHAR(16) NOT NULL,
    status SMALLINT NOT NULL,
    last_sync_time TIMESTAMP,
    last_sync_status VARCHAR(32),
    last_sync_error TEXT,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ai_mcp_server_key UNIQUE (key)
);

CREATE TABLE IF NOT EXISTS ai_mcp_tool (
    id BIGSERIAL PRIMARY KEY,
    server_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    exposed_name VARCHAR(256) NOT NULL,
    display_name VARCHAR(128),
    description TEXT,
    input_schema_json TEXT,
    risk_level VARCHAR(16) NOT NULL,
    status SMALLINT NOT NULL,
    sync_state VARCHAR(32) NOT NULL,
    last_sync_time TIMESTAMP,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ai_mcp_tool_server_name UNIQUE (server_id, name),
    CONSTRAINT uk_ai_mcp_tool_exposed_name UNIQUE (exposed_name)
);

CREATE TABLE IF NOT EXISTS ai_mcp_access_token (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    project_id BIGINT NOT NULL,
    scenario_id BIGINT,
    status SMALLINT NOT NULL,
    expires_at TIMESTAMP,
    last_used_time TIMESTAMP,
    last_used_ip VARCHAR(64),
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ai_mcp_access_token_hash UNIQUE (token_hash)
);

ALTER TABLE ai_mcp_audit_log
    ADD COLUMN IF NOT EXISTS tool_source VARCHAR(32),
    ADD COLUMN IF NOT EXISTS token_id BIGINT,
    ADD COLUMN IF NOT EXISTS server_key VARCHAR(64),
    ADD COLUMN IF NOT EXISTS external_tool_name VARCHAR(128),
    ADD COLUMN IF NOT EXISTS duration_ms BIGINT,
    ADD COLUMN IF NOT EXISTS request_summary_json TEXT,
    ADD COLUMN IF NOT EXISTS response_summary_json TEXT;
