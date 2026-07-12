# AI Gateway 后端启动配置

本文档面向本地开发、测试环境和生产部署，说明数据库与 Redis 配置如何加载。项目通过 Spring Boot Profile 区分环境，真实连接信息通过环境变量注入，避免把数据库密码写入源码或打包产物。

## 配置流转

```mermaid
flowchart TD
    A["来源: 本地 .env.local / IDE"] --> B["处理: 启动前导出环境变量"]
    C["来源: CI/CD、Docker、K8s Secret"] --> D["处理: 部署平台注入环境变量"]
    B --> E["状态: AI_GATEWAY_PROFILE"]
    D --> E
    E --> F["处理: Spring Boot 加载 application-*.properties"]
    F --> G["结果: dev/test/prod 使用各自数据库与 Redis"]
    F -->|生产变量缺失| H["兜底: 启动失败，避免误连默认库"]
```

## Profile 约定

| Profile | 适用场景 | 配置来源 |
| --- | --- | --- |
| `dev` | 本地开发 | 默认本地值或 `.env.local` 覆盖 |
| `test` | 固定测试环境、联调环境、验收环境 | 环境变量、CI/CD 变量或 Secret |
| `prod` | 生产环境 | 环境变量、部署平台 Secret |

`application.properties` 默认使用 `AI_GATEWAY_PROFILE=dev`，因此本地开发可以零配置启动。测试和生产环境应显式设置 `AI_GATEWAY_PROFILE`，并注入对应数据库与 Redis 连接信息。

## 本地 `.env.local`

从后端仓库根目录复制示例文件：

```bash
cp .env.example .env.local
```

按本机环境修改 `.env.local`。该文件可能包含数据库账号和密码，已被根目录 `.gitignore` 忽略，不应提交。

命令行启动前可以手动导出：

```bash
set -a
source .env.local
set +a
mvn -pl ai-gateway-application spring-boot:run
```

如果使用 IntelliJ IDEA，推荐把 `.env.local` 中的键值填入 Run Configuration 的 Environment variables，避免每次手动执行 `source`。

## 测试与生产部署

测试环境示例：

```bash
AI_GATEWAY_PROFILE=test
AI_GATEWAY_DATASOURCE_URL=jdbc:postgresql://test-db:5432/ai_gateway_test
AI_GATEWAY_DATASOURCE_USERNAME=ai_gateway_test
AI_GATEWAY_DATASOURCE_PASSWORD=change-me
AI_GATEWAY_REDIS_HOST=test-redis
AI_GATEWAY_REDIS_PORT=6379
AI_GATEWAY_REDIS_DATABASE=0
```

生产环境继续使用 `application-prod.properties`，其中数据库地址、账号、密码没有默认值。缺少必填环境变量时应用应启动失败，这是为了避免误连本地库、测试库或过期生产库。

## MCP 聚合网关

Gateway 同时开放两种入站协议，无需通过单值配置切换：

| Transport | Endpoint | 鉴权 |
| --- | --- | --- |
| Streamable HTTP | `/mcp` | `Authorization: Bearer uai_mcp_xxx` |
| SSE | `/sse`，消息提交 `/mcp/message` | `Authorization: Bearer uai_mcp_xxx` |

MCP 入口不接受后台 Sa-Token、`token: test1` 或自定义 Token Header。先在管理页面创建绑定 Project 的 MCP Access Token；Scenario 可选，留空时动态跟随 Project 当前默认场景。

Claude Code 配置样例：

```json
{
  "mcpServers": {
    "u-ai-gateway": {
      "type": "http",
      "url": "http://localhost:8080/mcp",
      "headers": {
        "Authorization": "Bearer uai_mcp_xxx"
      }
    }
  }
}
```

SSE 只需把 `type` 改为 `sse`、URL 改为 `http://localhost:8080/sse`。Codex 配置样例：

```toml
[mcp_servers.u-ai-gateway]
url = "http://localhost:8080/mcp"
http_headers = { Authorization = "Bearer uai_mcp_xxx" }
```

Gateway 保留 5 个上下文工具，并按 Token 的 Project、Scenario、Capability 绑定动态追加 `<serverKey>.<toolName>` 外部工具。风险等级只用于展示和审计，不限制工具可见性或调用。

外部 MCP Server 支持 `STREAMABLE_HTTP` 与 `SSE`。凭证格式固定为 `{"headers":{"Header-Name":"value"}}`，v0.1 原样保存但不通过查询接口回显。Server 可物理删除；删除前可查询 Tool、关系和受影响 Capability 数量，历史审计保留。

## MCP 验证

自动化回归：

```bash
./mvnw test
./mvnw -pl ai-gateway-application -am package -DskipTests
```

公网 MCP 冒烟是显式操作，不进入默认 CI。2026-07-11 已验证以下 Streamable HTTP Endpoint 的 `initialize`：

- `https://mcp.context7.com/mcp`
- `https://mcp.deepwiki.com/mcp`

显式验证 Context7 与 DeepWiki 的 `tools/list` 和只读 `tools/call`：

```bash
./mvnw -pl ai-gateway-modules/ai-gateway-ai/ai-gateway-ai-service -am \
  -Dtest=ExternalMcpSmokeTest -Dsurefire.failIfNoSpecifiedTests=false \
  -DexternalMcpSmoke=true test
```

真实 Gateway 冒烟需要 PostgreSQL、Redis、Context7/DeepWiki Server 快照，以及 Token 所属场景到对应 Capability/Server 的权限关系。Token 仅通过环境变量传入：

```bash
GATEWAY_MCP_TOKEN='uai_mcp_xxx' ./mvnw \
  -pl ai-gateway-modules/ai-gateway-ai/ai-gateway-ai-service -am \
  -Dtest=GatewayExternalMcpSmokeTest -Dsurefire.failIfNoSpecifiedTests=false \
  -DgatewayMcpSmoke=true test
```

该测试分别通过 `/mcp` 与 `/sse` 执行 `tools/list`，并调用 Context7 与 DeepWiki 的只读工具。完整客户端验收再通过 Token 页面复制 Claude Code/Codex 配置；Codex 0.133.0 的 URL 配置只支持 Streamable HTTP，不支持 SSE URL。

四向协议矩阵测试会临时注册本地 HTTP/SSE Server，并使用 UUID 自动创建、绑定和清理 Project、Scenario、Capability、Server、Token 与关系，不依赖共享环境固定主键：

```bash
./mvnw -pl ai-gateway-modules/ai-gateway-ai/ai-gateway-ai-service -am \
  -Dtest=McpGatewayFourWayIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false \
  -DgatewayMcpSmoke=true test
```

V1.0.0 发布验收使用更严格的显式入口，覆盖 Streamable HTTP 握手、Session、`initialized` 202、无效/过期/禁用 Token、内外工具权限、配置变化和审计 `SUCCESS`、`FAILED`、`UNKNOWN` 三态。Gateway 与 PostgreSQL 必须已经启动；后台 Token 只通过系统属性或环境变量传入：

```bash
GATEWAY_ADMIN_TOKEN='后台访问 Token' ./mvnw \
  -pl ai-gateway-modules/ai-gateway-ai/ai-gateway-ai-service -am \
  -Dtest=GatewayProtocolAcceptanceTest -Dsurefire.failIfNoSpecifiedTests=false \
  -DgatewayMcpAcceptance=true \
  -DgatewayMcpBaseUri=http://127.0.0.1:8080 test
```

如验收数据库不是本地默认连接，同时设置 `AI_GATEWAY_DATASOURCE_URL`、`AI_GATEWAY_DATASOURCE_USERNAME` 和 `AI_GATEWAY_DATASOURCE_PASSWORD`。这些变量只用于按本轮已记录主键清理临时核心配置；缺少 `GATEWAY_ADMIN_TOKEN` 时，显式验收会直接失败而不是跳过。
