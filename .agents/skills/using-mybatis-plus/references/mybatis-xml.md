# MyBatis XML Best Practices

## Core Rules

1. `Mapper XML` 负责复杂 SQL 和复杂映射，不要把这部分职责挪给 Wrapper。
2. 参数绑定默认使用 `#{}`，只有在“受控且白名单化的标识符”场景下才考虑 `${}`。
3. 结果映射一旦不再是简单实体直出，优先 `resultMap`，不要赌列名恰好能自动映射。
4. 动态 SQL 优先用官方标签：`<if>`、`<choose>`、`<where>`、`<trim>`、`<set>`、`<foreach>`。

## Mapper File Structure

建议每个 XML 先稳定这几个区域：

1. 公共列片段：`<sql id="BaseColumns">`
2. 公共 join 片段：`<sql id="BaseJoins">`
3. `resultMap`
4. 列表查询
5. 详情查询
6. 新增/批量新增
7. 更新/条件更新

这样做的目的不是形式统一，而是让 SQL 入口稳定、可读、可查。

## Result Mapping

优先 `resultMap` 的场景：

- 列名与属性名不一致
- 有别名
- 返回 DTO/VO，而不是实体
- 有一对一、一对多、嵌套对象映射
- 需要显式区分主键列和普通列

基础示例：

```xml
<resultMap id="userDetailMap" type="com.example.user.dto.UserDetailDto">
  <id property="id" column="id"/>
  <result property="name" column="name"/>
  <result property="deptName" column="dept_name"/>
</resultMap>
```

实践规则：

- 主键列显式写 `<id>`。
- DTO 查询不要偷懒用 `resultType`。
- join 查询里所有派生列都显式起别名。

## Dynamic SQL

### `<where>`

用于可选查询条件，自动处理多余的前导 `AND` / `OR`。

```xml
<where>
  <if test="req.name != null and req.name != ''">
    and u.name like concat('%', #{req.name}, '%')
  </if>
  <if test="req.status != null">
    and u.status = #{req.status}
  </if>
</where>
```

### `<set>`

用于选择性更新，自动去掉尾部逗号。

```xml
<update id="updateSelective">
  update sys_user
  <set>
    <if test="name != null">name = #{name},</if>
    <if test="status != null">status = #{status},</if>
    <if test="updateTime != null">update_time = #{updateTime},</if>
  </set>
  where id = #{id}
</update>
```

### `<trim>`

当你需要自定义前后缀规则，而 `<where>` / `<set>` 不够用时再上。

### `<foreach>`

用于 `IN` 查询、批量插入、批量更新参数展开。

```xml
<select id="selectByIds" resultType="com.example.user.entity.User">
  select id, name
  from sys_user
  where id in
  <foreach collection="ids" item="id" open="(" separator="," close=")">
    #{id}
  </foreach>
</select>
```

批量插入：

```xml
<insert id="batchInsert">
  insert into sys_user (id, name, status)
  values
  <foreach collection="list" item="item" separator=",">
    (#{item.id}, #{item.name}, #{item.status})
  </foreach>
</insert>
```

## Parameter Binding

默认规则：

- 值参数一律走 `#{}`。
- 表名、列名、排序字段、排序方向这类标识符不能直接信任输入。
- 必须动态切换排序字段时，先在 Java 侧做白名单映射，再把受控结果拼进 SQL。

危险示例：

```xml
order by ${sortField} ${sortDirection}
```

可接受前提：

- `sortField` 和 `sortDirection` 都已经在服务层映射为固定白名单值。
- 不是把前端原值原样透传进 XML。

## Reuse With `<sql>` and `<include>`

适合复用：

- 稳定列清单
- 稳定 join 片段
- 重复 where 子句的一部分

不要滥用：

- 只有一处使用的片段
- 复用后反而需要频繁跳转才能读懂 SQL

目标是减少重复，不是把一个查询切碎到不可阅读。

## Recommended Patterns

### 列表查询

- XML 写 SQL 本体
- DTO + `resultMap`
- where 条件用 `<where>`
- 排序显式写出

### 详情查询

- 明确列清单，不要默认 `select *`
- 如果有 join，所有列都显式别名

### 选择性更新

- 简单单表更新可以用 MP `LambdaUpdateWrapper`
- 一旦更新语句包含多条件分支、公共更新片段、数据库函数，改回 XML `<set>`

### 批量写入

- 批量 insert / in 查询优先 `<foreach>`
- 批量更新如果 SQL 过于数据库方言相关，单独维护，不要伪抽象

## Common Mistakes

| 错误 | 后果 | 修正 |
| --- | --- | --- |
| DTO 查询仍使用 `resultType` | 映射关系隐式，后续变更易坏 | 改用 `resultMap` |
| 对输入直接用 `${}` | 注入风险、排序字段失控 | 默认 `#{}`，标识符先白名单化 |
| `select *` 穿透到 join 查询 | 列冲突、映射模糊、网络浪费 | 显式列清单和别名 |
| 动态条件手写 `where 1 = 1` | 噪音大，SQL 可读性差 | 用 `<where>` |
| 选择性更新手写逗号管理 | 易生成非法 SQL | 用 `<set>` |
| 为了复用而过度拆 `<sql>` | 阅读成本上升 | 只抽稳定且高复用片段 |

## Official References

- MyBatis Mapper XML: `https://mybatis.org/mybatis-3/sqlmap-xml.html`
- MyBatis Dynamic SQL: `https://mybatis.org/mybatis-3/dynamic-sql.html`
