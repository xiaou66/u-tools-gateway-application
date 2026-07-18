-- 审计筛选候选按历史 key distinct，并按最近出现时间排序。
CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_scenario_time
    ON ai_mcp_audit_log (scenario_key, create_time DESC);

CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_server_time
    ON ai_mcp_audit_log (server_key, create_time DESC);

CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_tool_time
    ON ai_mcp_audit_log (tool_name, create_time DESC);

CREATE INDEX IF NOT EXISTS idx_ai_mcp_audit_log_source_time
    ON ai_mcp_audit_log (tool_source, create_time DESC);
