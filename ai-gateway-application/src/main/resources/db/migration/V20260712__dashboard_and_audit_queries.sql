-- 统一 V1 审计结果状态，避免 Dashboard 与查询筛选出现大小写双重语义。
UPDATE ai_mcp_audit_log
SET result_status = UPPER(result_status)
WHERE result_status IN ('success', 'failed', 'unknown');

-- 管理台以时间倒序为主，并按状态、Project、Token 组合缩小排障范围。
CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_create_time
    ON ai_mcp_audit_log (create_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_status_time
    ON ai_mcp_audit_log (result_status, create_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_project_time
    ON ai_mcp_audit_log (project_key, create_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_token_time
    ON ai_mcp_audit_log (token_id, create_time DESC);

COMMENT ON COLUMN ai_mcp_audit_log.result_status IS '调用结果状态：SUCCESS、FAILED 或 UNKNOWN';
