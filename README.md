# AI Gateway 后端开发与部署

本文档面向本地开发、自动化测试和受控内网部署人员，说明运行配置、真实身份认证、服务端授权与 MCP 凭据边界。项目通过 Spring Boot Profile 区分环境，真实连接信息通过环境变量注入，避免把数据库密码或 Token 写入源码和打包产物。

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

## 首位管理员引导

首次部署必须通过部署平台、终端环境或 IDE 注入以下三个变量，示例值均为占位符：

```bash
AI_GATEWAY_BOOTSTRAP_ADMIN_USERNAME='<initial-admin-username>'
AI_GATEWAY_BOOTSTRAP_ADMIN_DISPLAY_NAME='<initial-admin-display-name>'
AI_GATEWAY_BOOTSTRAP_ADMIN_PASSWORD='<initial-admin-password>'
```

```mermaid
flowchart TD
    A["来源: system_user 当前行数"] --> B["处理: 初始化器取得数据库引导锁"]
    B -->|已有任意用户| C["结果: 立即跳过，不读取引导配置"]
    B -->|用户表为空| D["状态: 检查三个引导变量"]
    D -->|任一字段为 null、空或空白| E["结果: 抛出脱敏异常，应用启动失败"]
    D -->|配置完整| F["处理: 校验密码并查询 super_admin"]
    F -->|密码非法或角色缺失| G["结果: 事务回滚，应用启动失败"]
    F -->|校验通过| H["结果: 创建强制改密的首位超级管理员"]
```

初始化器只在 `system_user` 为空时创建账号，并在同一事务中保存密码摘要、设置首次改密标记和绑定 `super_admin`。已有任意用户时立即结束，不读取三个引导字段，也不会覆盖现有账号。空库中三个变量任一为 `null`、空或空白时抛出固定脱敏异常并阻止应用启动；完整配置下，密码长度不是 8–32 个字符、密码包含完整用户名，或数据库缺少内置 `super_admin` 角色时，应用同样启动失败。引导密码不会写入日志、数据库明文字段、异常消息或审计。

## 身份、角色与授权

```mermaid
flowchart TD
    A["来源: 用户名和密码"] --> B["处理: 生产登录接口校验数据库身份"]
    B -->|成功| C["状态: 独立 Sa-Token 会话"]
    B -->|失败或用户禁用| D["结果: HTTP 200 / code 401"]
    C -->|首次登录| E["状态: 仅允许 me、改密和退出"]
    E -->|其他管理请求| F["结果: HTTP 200 / code 403"]
    E -->|真实改密接口成功| G["处理: 逐请求读取启用角色和固定权限码"]
    G -->|有权限| H["结果: HTTP 200 / code 0"]
    G -->|无权限| I["结果: HTTP 200 / code 403"]
```

控制台使用真实用户名和密码登录。首位管理员及管理员创建的临时密码账号都必须先完成首次改密。登录态最长 12 小时，连续 30 分钟无操作失效；同一账号允许多端并发，每个客户端使用独立 Token。

内置角色职责固定如下：

| 角色 | 职责边界 |
| --- | --- |
| `super_admin` | Sa-Token 全权限语义，负责系统身份、角色、审计和全部 AI 配置的保底管理 |
| `config_admin` | 管理 AI 配置并执行上下文调试，不管理系统用户、角色或系统审计 |
| `auditor` | 只读查看运行概览、MCP 审计和系统审计，不执行配置写入 |

权限目录由 Flyway 迁移和代码校验点共同固定，服务端注解授权与逐请求数据库查询是唯一安全边界。前端隐藏菜单或按钮只改善交互，不代表已经授权。第一版不支持动态创建权限码，也不缓存用户权限集合，因此角色权限变化会在原 Token 的下一次请求生效。

所有管理 HTTP 接口无论成功、未登录或无权限均返回 HTTP 200；客户端必须读取 `CommonResult.code`：`0` 表示成功，`401` 表示登录失效，`403` 表示已登录但当前状态或权限不允许访问。

## 用户与 MCP Token

```mermaid
flowchart TD
    A["来源: 启用且已完成改密的用户"] --> B["处理: 创建自有 MCP Token"]
    B --> C["状态: 数据库仅保存哈希，明文只返回一次"]
    D["来源: 管理员禁用用户"] --> E["处理: 同一数据库事务禁用用户及其全部 MCP Token"]
    E -->|提交成功| F["状态: 控制台会话注销，旧 MCP Token 禁用"]
    E -->|任一步失败| G["状态: 用户与 Token 变更整体回滚"]
    F --> H["结果: 原控制台 Token code 401，原 MCP Token 被拒绝"]
    I["来源: 管理员重新启用用户"] --> J["结果: 仅恢复用户，旧 MCP Token 保持禁用"]
```

所有启用且已完成首次改密的用户都可以创建、查看、禁用和删除自己的 MCP Token，不需要额外角色权限。创建响应只展示一次明文，后续自有列表不返回明文或哈希。

`ai:mcp-token:manage-all` 只允许管理员查看全部用户 Token 的安全元数据并禁用任意 Token，不能读取明文或哈希。禁用用户会同步禁用其全部 MCP Token；任一步失败时事务整体回滚。重新启用用户不会恢复旧 Token，需要用户重新创建。

## 本地运行与验证

本地运行需要 JDK 25、PostgreSQL 和 Redis。先准备 `.env.local` 并导出变量，再执行：

```bash
./mvnw -pl ai-gateway-application -am package -DskipTests
java -jar ai-gateway-application/target/ai-gateway-application-1.0.0.jar
```

自动化测试和发布前打包命令：

```bash
./mvnw test
./mvnw -pl ai-gateway-application -am package -DskipTests
```

系统第一版只适用于已建立网络隔离、访问控制、Secret 注入和日志权限管理的受控内网，不应直接暴露到公网。当前没有 MFA（多因素认证）、登录限流、验证码或登录失败锁定；这些能力不能由反向代理默认配置或前端交互替代。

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
