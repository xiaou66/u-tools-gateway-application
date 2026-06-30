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

## MCP 只读上下文服务

应用默认启用 Spring AI WebMVC MCP Server：

```properties
spring.ai.mcp.server.enabled=true
spring.ai.mcp.server.name=ai-gateway
spring.ai.mcp.server.version=0.1.0
spring.ai.mcp.server.protocol=STREAMABLE
```

本地联调时，如需使用 `test1` 测试 token，需要显式设置：

```bash
export AI_GATEWAY_DEV_TEST_TOKEN_ENABLED=true
```

Streamable HTTP 配置样例：

```json
{
  "mcpServers": {
    "ai-gateway": {
      "type": "http",
      "url": "http://localhost:8080/mcp",
      "headers": {
        "token": "test1"
      }
    }
  }
}
```

如客户端暂不兼容 Streamable HTTP，可切换到 SSE：

```bash
export AI_GATEWAY_MCP_SERVER_PROTOCOL=SSE
```

SSE 配置样例：

```json
{
  "mcpServers": {
    "ai-gateway": {
      "type": "sse",
      "url": "http://localhost:8080/sse",
      "headers": {
        "token": "test1"
      }
    }
  }
}
```

当前只暴露只读工具：`list_projects`、`list_scenarios`、`prepare_task_context`、`recommend_capabilities`、`get_capability_context`。`invoke_capability` 和 HTTP Proxy Tool 不在当前版本范围内。
