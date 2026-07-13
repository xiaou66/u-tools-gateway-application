# Task 3 实施报告：全局授权与 AI 域联动

## 结果

完成管理端默认认证边界、逐动作权限、用户禁用到 MCP Token 的同步撤销、全局 Token 安全管理、受保护上下文调试和 Dashboard 用户指标。

## 认证与授权流转

```mermaid
flowchart LR
    A["来源：/admin 请求"] --> B["处理：开发测试 Token 显式开关"]
    B --> C["处理：全局登录门禁"]
    C --> D["状态：实时用户启用与首次改密"]
    D --> E["处理：Sa-Token 注解权限"]
    E --> F["结果：业务接口"]
    C -->|未登录或用户禁用| G["结果：HTTP 200 / code 401"]
    D -->|首次改密且非白名单| H["结果：HTTP 200 / code 403"]
    E -->|权限或角色不足| H
```

- `/admin/system/auth/login` 精确匿名放行；CORS `OPTIONS` 预检不建立业务身份。
- 其他 `/admin/**` 默认要求登录，并逐请求读取用户启用与强制改密状态。
- 首次改密状态只允许当前用户、修改密码和退出端点。
- `NotPermissionException` 与 `NotRoleException` 统一映射 `code=403`，不修改 HTTP 状态。
- 开发测试 Token 继续只在 dev/test profile 与显式开关同时满足时生效。

## 用户禁用变更流转

```mermaid
flowchart LR
    A["来源：系统用户禁用"] --> B["处理：同步发布领域事件"]
    B --> C["处理：AI 域批量 UPDATE 有效 Token"]
    C --> D["状态：回填 affectedTokenCount"]
    D --> E["结果：写用户状态审计"]
    C -->|数据库或监听异常| F["结果：整体事务回滚"]
    E --> G["处理：提交后注销控制台会话"]
```

- 批量更新只处理目标用户仍启用的 MCP Token，重新启用用户不会恢复旧 Token。
- 监听器不捕获异常，失败沿同步事件调用栈传播，触发用户状态与 Token 状态整体回滚。
- 系统审计使用数据库实际影响行数记录 `affectedTokenCount`。

## 管理接口

- `GET /admin/ai/mcp-tokens/page-all`：要求 `ai:mcp-token:manage-all`，仅返回安全元数据。
- `PUT /admin/ai/mcp-tokens/disable-any`：要求 `ai:mcp-token:manage-all`，禁用任意用户 Token。
- `POST /admin/ai/context-debug/prepare`：要求 `ai:context:prepare`，复用 `TaskPreparationService`。
- 原 App Runtime 上下文接口和 MCP 协议认证实现未修改。
- 自有 MCP Token 接口仍不要求角色权限，但要求用户已登录、启用且完成首次改密。

## Dashboard

- 新增启用用户数与用户总数聚合。
- 未增加角色统计、安全趋势或其他超出 PRD 的指标。

## 测试驱动记录

- 保留并运行遗留 `AdminPermissionContractTest`：初始 3 failures、0 errors，原因均为缺少权限注解；实现后通过。
- 门禁测试初始因目标接口与拦截器缺失而 RED；实现后通过。
- `NotRoleException` 初始返回 500；实现后返回业务 403。
- 用户禁用监听测试初始因服务方法与监听器缺失而 RED；实现后通过并校验影响数量。
- Dashboard 用户指标测试初始因投影与查询缺失而 RED；实现后通过。
- 补充全局 Token 敏感字段契约、自有 Token 实时状态策略和 CORS 预检测试。

## 验证

最终验证命令：

```bash
perl -e 'alarm 60; exec @ARGV' ./mvnw test
```

实测结果：15.372 秒内 `BUILD SUCCESS`，全部 reactor 模块成功，0 failures、0 errors；
6 个依赖外部环境的既有 AI 集成测试按条件跳过。
