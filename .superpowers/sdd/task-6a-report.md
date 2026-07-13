# Task 6A：后端 HTTP 黑盒主验收与开发文档实施报告

## 结论

- 状态：DONE
- 基线提交：`c152d18`
- 生产缺口：个人改密成功后未写系统审计，已在原改密事务内补齐 `PASSWORD_CHANGED` 脱敏证据。
- 外部依赖：仅使用测试专用嵌入式 PostgreSQL；不依赖 Redis、外部 MCP Server 或公网。

## 装配边界

主验收直接启动生产 `AiGatewayApplication`，使用 `MockMvc` 经过真实 Spring MVC `/admin` 与 `/app` 路由。以下组件均使用生产实现：

- Web 前缀、全局异常处理、管理端默认认证拦截器与 Sa-Token 注解拦截器。
- 认证、用户、角色、权限、审计和 MCP Token Controller、Service、Repository/Mapper。
- Flyway 全量迁移、MyBatis-Plus、数据源事务、同步用户禁用事件和提交后控制台会话注销。
- MCP Bearer Token 解析与认证拦截器；测试只提供 `/mcp/acceptance` 成功探针，认证失败在到达探针前由生产拦截器输出 JSON-RPC 401。

Redis、缓存、MCP 双 Transport 运行时和外部 MCP 定时同步不属于本验收目标，在测试属性中关闭。Sa-Token 使用其无外部存储时的真实内存会话实现，不替换认证、授权或业务服务。

```mermaid
flowchart TD
    A["来源: MockMvc HTTP 请求"] --> B["处理: 生产 MVC 前缀、认证与权限门禁"]
    B --> C["处理: 生产 Controller、Service、Mapper 与事务"]
    C --> D["状态: 嵌入式 PostgreSQL + Flyway 真实表结构"]
    D -->|提交成功| E["结果: CommonResult 或 MCP JSON-RPC 响应"]
    C -->|事务内监听失败| F["状态: 用户与 MCP Token 整体回滚"]
    B -->|未登录或未授权| G["结果: HTTP 200 / code 401 或 403"]
    B -->|MCP Token 无效| H["结果: HTTP 401 / JSON-RPC -32001"]
```

## HTTP 主验收链

唯一主用例 `SystemIdentityHttpAcceptanceTest` 按以下顺序执行：

1. 空用户表消费三个引导配置，验证只创建一名绑定 `super_admin` 的用户。
2. 引导管理员真实登录，取得 Sa-Token，验证 `mustChangePassword=true`。
3. 改密前访问权限目录得到 HTTP 200 + `code=403`，真实改密后访问成功。
4. 管理员创建自定义角色，赋予 `system:user:read`，创建无角色普通用户，再显式分配角色；临时密码只从创建响应读取。
5. 普通用户用临时密码登录并改密，用户分页返回 `code=0` 且不回显临时密码；用户更新返回 `code=403`。
6. 管理员把角色权限替换为读、写权限，普通用户原 Token 下一次更新请求立即返回 `code=0`。
7. 普通用户通过 `/app/ai/mcp-tokens/create` 创建真实自有 Token；自有列表和全局元数据分页均不定义明文、哈希或密码摘要字段。
8. 生产 MCP 拦截器接受新 Token；管理员禁用用户后，数据库中用户与 Token 同时禁用且审计记录实际影响数为 1。
9. 普通用户原控制台 Token 下一次请求得到 HTTP 200 + `code=401`，原 MCP Token 下一次请求得到 HTTP 401 + JSON-RPC `-32001`。
10. 系统审计 HTTP 分页包含登录、个人改密、用户创建、角色创建、角色权限变化、用户角色变化和用户禁用证据；HTTP 响应与持久化审计均不含本轮密码、临时密码、两个控制台 Token、MCP Token 明文或哈希。

## RED / GREEN 事实

### 装配修正

首轮上下文解析因错误地把两个项目 starter 配置类放入 `spring.autoconfigure.exclude` 而失败；移除无效项后，第二轮因 Redisson 主动连接本机 Redis 而失败。两次都未进入业务断言，属于测试外部设施边界修正，不计作产品行为 RED。最终只排除 Spring Redis 与 Redisson 自动配置，未建立平行安全实现。

### 真实业务 RED

命令：

```bash
./mvnw -pl ai-gateway-application -am \
  -Dtest=SystemIdentityHttpAcceptanceTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

首次到达完整业务断言时，前九段主链均已通过，最终审计事件集合缺少 `PASSWORD_CHANGED`：`Tests run: 1, Failures: 1, Errors: 0, Skipped: 0`，Maven 总耗时 6.574 秒。失败断言保留不变。

### 最小 GREEN

- `SystemAuditEventTypes` 新增稳定事件码 `PASSWORD_CHANGED`。
- `SystemAuthServiceImpl.changePassword` 在更新密码摘要和解除首次改密后，同一事务写入只含用户身份快照的审计；不保存当前密码、新密码或密码摘要，审计失败会回滚改密。
- 定向验收最终结果：`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`，Maven 总耗时 6.341 秒。

## README

根 README 已面向本地开发、自动化测试和受控内网部署人员补充：

- 三个引导管理员环境变量、空表限制、缺失/非法配置规则和密码不进入日志。
- 真实登录、首次改密、三个内置角色、固定权限码、服务端唯一授权边界和实时生效语义。
- 12 小时最长会话、30 分钟无操作失效、多端独立 Token 和 HTTP 200 + `CommonResult.code` 协议。
- 自有 MCP Token、`ai:mcp-token:manage-all` 元数据边界、用户禁用事务和重新启用不恢复旧 Token。
- JDK/PostgreSQL/Redis 前提、本地运行、测试、打包、受控内网边界，以及第一版不含 MFA、登录限流、验证码或失败锁定。

## 最终验证

| 验证项 | 结果 | 耗时 |
| --- | --- | --- |
| 定向 HTTP 主验收 | 1 项，0 失败，0 错误，0 跳过，`BUILD SUCCESS` | Maven 6.341 秒 |
| `./mvnw test`，60 秒硬超时 | 共 232 项，0 失败，0 错误；6 个既有显式外部冒烟按开关跳过，`BUILD SUCCESS` | Maven 17.364 秒，wall 18.07 秒 |
| `./mvnw -pl ai-gateway-application -am package -DskipTests` | `BUILD SUCCESS` | Maven 1.253 秒，wall 2.03 秒 |
| `git diff --check` | 无输出 | 通过 |

全量模块汇总为：Web 9、MyBatis 6、Cache 3、System API 1、System Service 59、AI API 0、AI Service 143、Application 11，共 232 项。

## 自审

- 新增测试文件 412 行；README 223 行；修改后的生产文件分别为 216 行和 45 行，均低于 1000 行。
- 新增/修改方法均不超过 150 行，位置参数最多 3 个，嵌套不超过 3 层；没有魔法业务值、`@Disabled`、assume、吞异常或 fallback。
- 新增和修改的 Java 文件级、类型、字段、方法及记录类型均使用中文注释。
- 示例凭据均为明显占位符；测试密码是封闭嵌入式数据库使用的合成夹具，不写生产日志或审计。

## 文件列表

- `ai-gateway-application/src/test/java/com/ai/gateway/integration/SystemIdentityHttpAcceptanceTest.java`
- `ai-gateway-modules/ai-gateway-system/ai-gateway-system-service/src/main/java/com/ai/gateway/module/system/audit/service/SystemAuditEventTypes.java`
- `ai-gateway-modules/ai-gateway-system/ai-gateway-system-service/src/main/java/com/ai/gateway/module/system/auth/service/SystemAuthServiceImpl.java`
- `README.md`
- `.superpowers/sdd/task-6a-report.md`

## Concerns

无阻塞项。全量测试中的 6 个跳过项是仓库既有、必须由显式开关和外部基础设施触发的公网/协议冒烟；本任务新增 HTTP 主验收没有跳过或条件放宽。

## 审查修复追加

### 验收断言加固

- `MockMvc` 关闭失败时完整请求/响应打印；`assertBusinessCode` 的失败消息只报告 `CommonResult.code` 语义，不再附带可能含控制台 Token、临时密码或 MCP Token 的 HTTP body。
- 明文、Token 哈希和密码摘要字段断言只报告命中的字段名，不输出原响应；失败改密的摘要一致性使用布尔比较，避免 JUnit expected/actual 展开摘要值。
- `CommonResult.code` 和 MCP JSON-RPC `error.code` 均先验证字段存在、非 `null`、JSON 整数且在 Java 整数范围内，再比较期望值，缺失字段不能默认转换为成功码 `0`。
- 主链在管理员成功改密前增加一次错误当前密码的真实 HTTP 请求，验证 `code=400`，并比较前后密码摘要、`force_password_change` 与 `PASSWORD_CHANGED` 审计数量，证明失败路径没有部分更新。
- 最终系统审计 HTTP 响应按 `PASSWORD_CHANGED + targetId` 精确断言：引导管理员和普通用户各恰好一条成功改密审计，而非只校验事件集合存在。

本轮没有修改生产代码。加固后的主验收首次运行即通过，没有制造 RED。

### 用户禁用回滚证据

主 HTTP 黑盒没有新增测试故障注入。主链中的 JDBC 查询仅用于证明用户与 MCP Token 的同事务提交终态、数据库 Token 哈希边界和持久化审计脱敏；所有授权允许、拒绝、权限即时生效和 Token 失效仍通过真实 HTTP 断言。

事务失败回滚由既有 `SystemUserDisabledTransactionIntegrationTest.listenerFailureShouldRollbackUserAndTokenChanges` 提供：该用例在嵌入式 PostgreSQL 与生产 Service、Mapper、事件监听器和事务中，让后置同步监听器抛错，并验证用户状态、全部 MCP Token 状态及审计整体回滚。本轮已与主验收同次定向运行，不依赖历史结果。

### README 精确化

首位管理员说明已按生产 initializer 的真实顺序拆分：已有任意用户时立即跳过且不读取引导配置；空库但配置全部缺失或部分缺失时不创建账号、应用继续启动；空库且配置完整时，密码长度非法、包含完整用户名或缺少内置 `super_admin` 角色会使事务回滚并导致启动失败。

### 审查后验证

| 验证项 | 结果 | 耗时 |
| --- | --- | --- |
| `SystemIdentityHttpAcceptanceTest` | 1 项，0 失败，0 错误，0 跳过 | 4.479 秒 |
| `SystemUserDisabledTransactionIntegrationTest` | 4 项，0 失败，0 错误，0 跳过；包含监听器失败回滚 | 1.254 秒 |
| 双定向 Maven 命令 | `BUILD SUCCESS` | Maven 6.851 秒，wall 7.88 秒 |
| `./mvnw test`，60 秒硬超时 | 共 232 项，0 失败，0 错误；6 个既有显式外部冒烟按开关跳过，`BUILD SUCCESS` | Maven 17.489 秒，wall 18.20 秒 |
| `./mvnw -pl ai-gateway-application -am package -DskipTests` | `BUILD SUCCESS` | Maven 0.964 秒，wall 1.68 秒 |
| `git diff --check` | 无输出 | 通过 |

审查后测试文件为 490 行；新增/修改方法仍不超过 150 行，位置参数不超过 3 个，嵌套不超过 3 层。
