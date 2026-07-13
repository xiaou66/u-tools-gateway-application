# Task 2 实施与自审报告

## 结论

已实现认证、用户、角色、只读权限目录、数据库实时授权数据源和系统审计业务接口。未提前实现 Task 3 的全局 HTTP 登录门禁、业务权限注解或异常 HTTP 契约，也未增加 AI 模块监听器。

## 实现范围

- 认证：真实用户名密码、大小写规范化、统一 `401` 文案、12 小时最长会话、30 分钟无操作失效、多端独立 Token、当前身份、退出、个人改密和首次改密访问策略。
- 用户：分页、详情、创建、资料更新、启停、临时密码、密码重置、角色集合乐观锁、自我管理限制、最后超级管理员保护、超级管理员变更二次密码。
- 角色：分页、详情、创建、资料更新、启停、受限删除、内置角色保护、权限集合乐观锁、非超级管理员可授予权限子集。
- 权限：固定目录只读查询；`StpInterface` 每次从数据库读取启用用户、启用角色和权限并集，`super_admin` 返回 `*`。
- 审计：规定身份与授权事件、安全摘要白名单、组合筛选倒序分页、详情、操作者快照、二次认证清空；清空只操作系统审计表并留下新的清空证据。

## TDD 证据

- 认证：缺失服务编译 RED，随后 4 个服务行为测试 GREEN。
- 用户：缺失服务编译 RED，随后 7 个服务行为测试 GREEN；补充“普通管理员禁用超级管理员”得到真实断言 RED，再实现为 8/8 GREEN。
- 角色：缺失服务编译 RED，随后 6 个服务行为测试 GREEN。
- 审计：缺失服务编译 RED，随后 3 个服务行为测试 GREEN。
- 首次改密门禁支撑：缺失策略编译 RED，随后 2 个策略测试 GREEN。

## 自审结果

### Standards

并行 Standards 审查指出的 4 参数和中文 JavaDoc 缺口已修复。生产与新增测试代码参数扫描无超过 3 个位置参数的方法；核心文件均低于 1000 行。审计目标类型与结果状态已提取为稳定常量。用户角色和角色权限集合替换保持在各自聚合事务仓库，不抽取跨聚合通用模板。

### Spec

Spec 子代理因全局 agent 槽位上限无法启动，主代理逐项核对简报和 PRD。核对时补充了登录失败审计独立事务、普通管理员不得禁用超级管理员、创建用户直接授予 `super_admin` 的二次认证、精确首次改密路径白名单。Task 3 仍需把 `SystemRestrictedAccessPolicy` 接入全局请求门禁并添加具体权限校验。

## 验证

```bash
perl -e 'alarm 60; exec @ARGV' ./mvnw \
  -pl ai-gateway-modules/ai-gateway-system/ai-gateway-system-service -am test
```

结果：`BUILD SUCCESS`；系统 service `38` 个测试通过，整个 reactor `49` 个测试通过，`0` failures、`0` errors、`0` skipped；耗时 `5.173 s`。

已知输出仅包含 Maven/JDK、Mockito 动态 agent 与 Argon2 JNA 的依赖级弃用/原生访问警告，本次新增源码编译无警告。

## 审查修复追加（2026-07-13）

- 将认证、用户、角色、权限和系统审计 Controller/VO 全部迁入 `controller.admin` / `controller.admin.vo`，真实 MVC 测试验证 22 条路由均为 `/admin/system/**`。
- 修正当前 Token 注销为 `StpUtil.logoutByTokenValue(StpUtil.getTokenValue())`；真实 Sa-Token 内存 DAO 测试验证只注销当前设备 Token。
- 新增稳定 PostgreSQL 事务锁 `system.super-admin-guard`；所有可能减少启用超级管理员数量的用户禁用和角色集合替换均先取锁。真实 PostgreSQL 双事务测试验证第二事务在第一事务提交前阻塞。
- 新增严格 after-commit 执行器。用户禁用和密码重置只注册提交后全部会话注销；回滚不执行，缺少真实事务明确失败，执行异常不吞掉。
- `SystemUserDisabledEvent` 改为同步结果回填模型；Task 3 监听器必须调用 `reportAffectedTokenCount`，未回填会使禁用事务明确失败。用户禁用审计记录 `affectedTokenCount`。
- 用户状态、用户角色集合和角色权限集合审计均记录结构化 `before` / `after`；嵌套状态再次执行安全字段白名单，密码、Token 与摘要字段无法通过嵌套键进入审计。

追加验证命令：

```bash
perl -e 'alarm 60; exec @ARGV' ./mvnw \
  -pl ai-gateway-modules/ai-gateway-system/ai-gateway-system-service -am test
```

追加结果：`BUILD SUCCESS`；系统 service `47` 个测试通过，整个 reactor `58` 个测试通过，`0` failures、`0` errors、`0` skipped；耗时 `5.679 s`。
