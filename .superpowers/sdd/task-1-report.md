# Task 1 实施报告：系统身份数据模型、密码与引导初始化

## Status

完成。Task 1 范围内的数据模型、固定权限契约、用户禁用事件、Argon2id 密码服务、临时密码生成和首位超级管理员引导初始化均已实现；未提前实现登录、授权 Service/Controller 或 Task 2 内容。

## 实施内容

- 新增 `system_user`、`system_role`、`system_permission`、`system_user_role`、`system_role_permission`、`system_operation_audit` 六张表。
- 用户名和角色编码分别使用规范化列及数据库唯一约束；用户与角色均包含非空授权版本列；两张关系表均包含联合唯一约束。
- 迁移逐条预置 PRD 的 47 个固定权限码，以及 `super_admin`、`config_admin`、`auditor` 三个内置角色。
- `config_admin` 和 `auditor` 使用具体权限码逐条绑定；未创建通配前缀权限。`super_admin` 保留给后续 Sa-Token 全权限语义处理。
- 新增六类 DO 与 Mapper，并公开 `SystemPermissionCodes` 和 `SystemUserDisabledEvent` 契约。
- 引入 `argon2-jvm 2.12`，使用 Argon2id、19 MiB 内存、2 次迭代、并行度 1。
- 临时密码使用 `SecureRandom`，固定 16 位，保证包含可读字母、数字和符号并安全洗牌。
- 引导配置前缀为 `ai-gateway.system.bootstrap-admin`，显式映射 `AI_GATEWAY_BOOTSTRAP_ADMIN_USERNAME`、`AI_GATEWAY_BOOTSTRAP_ADMIN_DISPLAY_NAME`、`AI_GATEWAY_BOOTSTRAP_ADMIN_PASSWORD`。
- 引导流程仅在用户表为空且配置完整时执行；事务内创建启用用户、写入密码摘要、设置强制改密并绑定 `super_admin`。
- 已有用户时在读取引导配置字段前返回；缺失配置不创建；不合规密码明确终止启动；代码不记录用户名、显示名或明文密码日志。
- 新增 `SystemBootstrapAdminDataAccess`，将三个 Mapper 收敛为一个持久化边界，使初始化器构造参数符合项目最多 3 个位置参数的限制。

## TDD 证据

1. 权限与密码 RED：定向测试先因缺少 `SystemPermissionCodes`、密码服务而编译失败。
2. 权限与密码 GREEN：`SystemPermissionCodesTest` 1 个、`SystemPasswordServiceImplTest` 2 个测试通过。
3. 引导初始化 RED：测试先因缺少 `SystemBootstrapAdminProperties`、`SystemBootstrapAdminInitializer` 而编译失败。
4. 引导初始化 GREEN：空表创建、非空表忽略、缺失配置不创建、密码长度失败、密码包含用户名失败共 5 个测试通过。
5. 空格密码 RED：新增“8 个空格符合策略”测试后，确认旧完整性判断未创建用户，测试失败。
6. 空格密码 GREEN：将密码缺失定义为 `null` 或空串后，引导初始化 6 个测试通过。

## 验证结果

- `perl -e 'alarm 60; exec @ARGV' ./mvnw -pl ai-gateway-modules/ai-gateway-system/ai-gateway-system-service -am test`
  - `ai-gateway-system-service`：11 tests，0 failures，0 errors。
  - `ai-gateway-system-api`：1 test，0 failures，0 errors。
  - 上游 Web/MyBatis：10 tests，0 failures，0 errors。
  - Reactor：`BUILD SUCCESS`，总耗时 3.601 秒。
- `./mvnw -pl ai-gateway-application -am -DskipTests package`
  - 14 个 reactor 模块全部 `SUCCESS`，应用可完成打包。
- 静态核对：迁移和 Java 常量均为 47 个唯一权限码；迁移未使用 `LIKE` 或数据库通配前缀；源码与迁移未出现默认密码或硬编码凭据。

## 自审

- 未发现阻断性或高优先级问题。
- 初始化器事务覆盖用户与用户角色关系两次写入，任一步失败均回滚。
- 非空用户表路径不调用密码服务和角色查询，避免重复消费引导凭据。
- 密码摘要实体仅保存哈希；测试明确验证实体字符串不包含引导明文。
- 新增函数均低于 150 行，构造函数最多 3 个位置参数，嵌套深度和圈复杂度符合限制。

## 关注点

- `argon2-jvm` 通过 JNA 加载本地实现，Java 25 测试会输出 native access 警告，但当前编码与校验均成功；后续升级到默认阻止受限本地调用的 JDK 时需要配置 native access 或重新评估实现库。

## 审查修复收口（2026-07-13）

### 五项要求核对

1. 应用模块显式声明 `flyway-core` 与 `flyway-database-postgresql` 运行时依赖；`FlywayRuntimeDependencyTest` 验证两个运行时类均可加载。
2. `FlywayMigrationIntegrationTest` 使用嵌入式 PostgreSQL 17.5 执行生产目录全部 7 条迁移；`system_user` 按 PostgreSQL 保留字要求统一使用双引号，六张身份表、47 个权限码、3 个内置角色和具体角色权限关系均通过数据库查询断言。
3. 引导初始化先获取 PostgreSQL 事务级 advisory lock，再检查用户表；单元测试验证调用顺序，数据库集成测试验证锁在事务内互斥并在事务结束后自动释放。
4. `SystemUserDO.passwordHash` 使用 `@ToString.Exclude`，测试验证实体字符串既不包含引导明文，也不包含密码摘要。
5. 密码测试显式验证 Argon2id 参数 `m=19456,t=2,p=1`，并覆盖 8、32、33 字符三个边界。

### RED / GREEN

- RED：审查基线缺少 Flyway 运行时依赖与真实 PostgreSQL 迁移测试；`system_user` 未引用时无法在 PostgreSQL 17.5 建表；多实例引导没有数据库互斥；实体字符串会包含 `passwordHash`；Argon2id 参数及 8/32/33 字符边界没有回归断言。本次接管时修复已位于未提交差异中，因此未回退工作区重复制造失败。
- GREEN：`./mvnw -pl ai-gateway-application -am -Dtest=FlywayRuntimeDependencyTest,FlywayMigrationIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` 通过，3 tests，0 failures，0 errors；Flyway 成功验证并应用 7 条迁移，最终版本为 `v20260713`。
- GREEN：`perl -e 'alarm 60; exec @ARGV' ./mvnw -pl ai-gateway-modules/ai-gateway-system/ai-gateway-system-service -am test` 通过；系统 API 1 个测试、系统 Service 15 个测试及上游 Web/MyBatis 10 个测试均为 0 failures、0 errors。
- GREEN：`./mvnw -pl ai-gateway-application -am package -DskipTests` 通过，14 个 Reactor 模块全部 `SUCCESS`，Spring Boot 可执行 JAR 完成重打包。

### 当前关注点

- 嵌入式 PostgreSQL 测试会刻意触发一次 `lock timeout` 来证明第二个事务无法并发取得引导锁；该数据库错误日志是预期断言路径，不是测试失败。
- Java 25 仍会输出 Maven `Unsafe`、Mockito 动态 agent 与 JNA native access 的未来兼容性警告；本次命令退出码均为 0，这些警告不影响当前 Task 1 行为。
