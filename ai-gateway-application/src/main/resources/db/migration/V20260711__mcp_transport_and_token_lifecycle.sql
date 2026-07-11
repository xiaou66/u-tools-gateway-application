-- MCP Server 配置版本用于在 Endpoint、Transport 或凭证变化后废弃旧远程会话。
ALTER TABLE ai_mcp_server
    ADD COLUMN IF NOT EXISTS config_version BIGINT NOT NULL DEFAULT 1;

-- Token 鉴权同时按状态和过期时间判断，索引避免令牌规模增长后退化为全表扫描。
CREATE INDEX IF NOT EXISTS idx_ai_mcp_token_expiry
    ON ai_mcp_access_token (status, expires_at);
