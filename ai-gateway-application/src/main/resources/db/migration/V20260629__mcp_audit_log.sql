create table if not exists ai_mcp_audit_log (
    id bigserial primary key,
    user_id bigint,
    client_type varchar(64),
    tool_name varchar(128) not null,
    project_key varchar(64),
    scenario_key varchar(64),
    capability_key varchar(64),
    request_summary varchar(256),
    result_status varchar(32) not null,
    error_message varchar(512),
    create_time timestamp not null,
    update_time timestamp not null
);

comment on table ai_mcp_audit_log is 'AI Gateway MCP 只读工具调用审计日志';
comment on column ai_mcp_audit_log.user_id is '调用用户 ID，未登录或鉴权失败时允许为空';
comment on column ai_mcp_audit_log.client_type is '客户端类型，例如 codex 或 claude-code';
comment on column ai_mcp_audit_log.tool_name is 'MCP 工具名称';
comment on column ai_mcp_audit_log.project_key is '项目唯一标识摘要';
comment on column ai_mcp_audit_log.scenario_key is '场景唯一标识摘要';
comment on column ai_mcp_audit_log.capability_key is '能力唯一标识摘要';
comment on column ai_mcp_audit_log.request_summary is '请求摘要，不保存完整 Skill 正文或响应体';
comment on column ai_mcp_audit_log.result_status is '调用结果状态，success 或 failed';
comment on column ai_mcp_audit_log.error_message is '失败原因摘要，长度受限';
