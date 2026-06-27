# MyBatis-Plus Boundaries And Recommended Usage

## Core Rules

1. MyBatis-Plus 解决的是重复 CRUD，不是替代 SQL 设计。
2. 单表查询和常规条件更新优先 MP；复杂查询、复杂映射优先 XML。
3. 默认使用 Lambda Wrapper，避免字符串字段名。
4. MP 提供的分页、逻辑删除、自动填充都是增强能力，但都应服务于清晰 SQL，而不是遮蔽 SQL。

## CRUD Baseline

优先级：

1. `BaseMapper<T>` 负责基础持久层操作。
2. `IService<T>` / `ServiceImpl` 负责 Service 层通用 CRUD 语义。
3. 业务差异化查询通过“自定义 Mapper 方法 + XML”承载。

适合直接使用 MP 的场景：

- `getById`
- `save` / `saveBatch`
- `removeById`
- 单表条件查询
- 单表条件更新
- 单表分页

不适合继续硬用 MP 的场景：

- 多表 join
- 报表统计
- 聚合、窗口函数、复杂分组
- 返回 DTO/VO 且映射关系不再简单

## Wrapper Usage

默认使用：

- `LambdaQueryWrapper<T>`
- `LambdaUpdateWrapper<T>`
- `Wrappers.lambdaQuery()`
- `Wrappers.lambdaUpdate()`

示例：

```java
LambdaQueryWrapper<User> query = Wrappers.<User>lambdaQuery()
    .eq(User::getStatus, status)
    .like(StringUtils.hasText(name), User::getName, name)
    .orderByDesc(User::getId);
```

实践规则：

- Wrapper 只做“条件表达”。
- 一旦开始表达复杂 select 列、join、聚合，回 XML。
- 不要把前端传入的 SQL 片段直接塞给 Wrapper 的 SQL 拼接能力。

## Pagination

官方推荐分页插件：

```java
@Bean
public MybatisPlusInterceptor mybatisPlusInterceptor() {
    MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
    interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
    return interceptor;
}
```

### `Page` / `IPage` 作为入出参对象

常见且合理的传法是：

- controller 先创建 `new Page<>(current, size)`
- service 或 mapper 方法以 `IPage<?>`、`IPage<T>` 或 `Page<T>` 接收
- SQL 执行后继续从同一个 `page` 实例读取 `total`、`current`、`size`

示例：

```java
Page<UserListRow> page = new Page<>(req.getPage(), req.getPageSize());
List<UserListRow> rows = userMapper.selectUserPage(page, req);

long total = page.getTotal();
long current = page.getCurrent();
long size = page.getSize();
```

或者：

```java
public interface UserMapper {

    IPage<UserListRow> selectUserPage(IPage<?> page, @Param("req") UserQuery req);
}
```

这个模式适合把分页元数据交给 MyBatis-Plus 维护，controller 只负责创建分页对象并在查询后读取结果。

边界：

- 如果 service 层要保持技术栈无关，不要把 `IPage` 继续向更高层扩散，改用自定义分页 DTO。
- 如果方法只关心分页元数据，`IPage<?>` 合理。
- 如果方法还要直接承载结果记录，优先 `IPage<VO>` 或 `Page<VO>`，类型更清晰。

实践规则：

- 单数据源显式设置 `DbType`。
- `v3.5.9+` 需要单独引入 `mybatis-plus-jsqlparser`。
- 自定义分页查询推荐“`Page<?>` + 自定义 Mapper + XML”。
- 返回类型如果是 `IPage<?>`，入参 `IPage<?>` 不能传 `null`。

推荐模式：

```java
IPage<UserListRow> selectUserPage(Page<UserListRow> page, @Param("req") UserQuery req);
```

这让分页能力继续由 MP 托管，SQL 本体仍由 XML 保持清晰。

## Logical Delete

逻辑删除适合：

- 业务需要保留历史数据
- 查询默认只看未删除数据

常见配置：

```yaml
mybatis-plus:
  global-config:
    db-config:
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0
```

实践规则：

- 逻辑删除字段只承担“删除语义”，不要混入业务状态。
- 官方文档明确插入时逻辑删除字段值不受限制；默认值策略需要你自己定。
- 如果业务强依赖唯一索引复用，先评估逻辑删除字段与索引设计。

## Auto Fill

自动填充依赖：

- `@TableField(fill = ...)`
- `MetaObjectHandler`

示例：

```java
@Component
public class DefaultMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }
}
```

实践规则：

- 插入和更新字段职责分清。
- 使用 `update(entity, wrapper)` 时，`entity` 不要传 `null`，否则自动填充无法工作。

## Primary Key Strategy

常见注解：

- `@TableName`
- `@TableId`
- `@TableField`
- `@TableLogic`
- `@KeySequence`

实践规则：

- 常规业务表优先单一主键。
- 需要 MP 默认分配 ID 时，按官方主键策略使用 `IdType`。
- 序列型数据库按官方模式使用 `@KeySequence` + `IdType.INPUT`。

## Common Mistakes

| 错误 | 后果 | 修正 |
| --- | --- | --- |
| 把 MP 当 ORM 完全遮蔽 SQL | 排查困难，复杂查询失控 | 明确 MP 只管高频 CRUD |
| 继续使用字符串字段名 | 重构字段时易漏改 | 默认 Lambda Wrapper |
| 复杂分页仍用 Wrapper 硬拼 | SQL 不可读 | 自定义 Mapper + XML |
| 忘配分页插件 | 分页不生效 | 配 `MybatisPlusInterceptor` |
| `v3.5.9+` 忘加 `mybatis-plus-jsqlparser` | 分页插件不可用 | 补官方依赖 |
| `update(entity, wrapper)` 传 `null` | 自动填充失效 | 传非空实体 |
| 把逻辑删除字段复用为业务状态 | 语义混乱 | 删除语义与业务状态分离 |

## Official References

- MyBatis-Plus Introduction: `https://baomidou.com/en/introduce/`
- MyBatis-Plus Persistence Layer Interface: `https://baomidou.com/en/guides/data-interface/`
- MyBatis-Plus Wrapper: `https://baomidou.com/en/guides/wrapper/`
- MyBatis-Plus Pagination Plugin: `https://baomidou.com/en/plugins/pagination/`
- MyBatis-Plus Auto-Fill Fields: `https://baomidou.com/en/guides/auto-fill-field/`
- MyBatis-Plus Logical Delete: `https://baomidou.com/en/guides/logic-delete/`
- MyBatis-Plus Annotation Configuration: `https://baomidou.com/en/reference/annotation/`
- MyBatis-Plus Primary Key Strategy: `https://baomidou.com/en/guides/key-generator/`
