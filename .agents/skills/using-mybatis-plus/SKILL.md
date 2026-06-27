---
name: using-mybatis-plus
description: Use when implementing persistence with MyBatis and MyBatis-Plus, especially when deciding between Mapper XML and MyBatis-Plus CRUD, Wrapper conditions, pagination, logical delete, auto-fill, and result mapping.
---

# Using MyBatis-Plus

## Overview

MyBatis is the SQL and mapping foundation. MyBatis-Plus is an enhancement layer that reduces repetitive CRUD code, but it does not replace `Mapper XML`, `resultMap`, or MyBatis dynamic SQL.

**Core principle:** complex SQL and mapping stay in MyBatis XML; repetitive single-table CRUD stays in MyBatis-Plus.

## When to Use

- 需要判断查询应该写在 `Wrapper` 里，还是写成 `Mapper XML`。
- 需要设计 `resultMap`、动态 SQL、分页查询、批量写入、条件更新。
- 需要配置或使用 `BaseMapper`、`IService`、分页插件、逻辑删除、自动填充、主键策略。

不适用：
- 使用的是 JPA、Hibernate、jOOQ 等非 MyBatis 技术栈。
- 只想查某个单一 API 参数，而不是形成稳定的 Mapper 层实践。

## Decision Guide

1. 单表基础 CRUD：
   用 `BaseMapper` / `IService` / `LambdaQueryWrapper`。
2. 单表分页，但列选择、排序、过滤稍复杂：
   优先“自定义 Mapper 方法 + XML”，保留 MP 分页能力。
3. 多表 join、聚合、窗口函数、嵌套对象、DTO 映射：
   直接写 `Mapper XML` + `resultMap`。
4. 只要你开始关心 SQL 可读性，而不是 Java 链式调用的连贯性：
   回到 XML。

## Read Only What You Need

按需读取，默认只读当前 `SKILL.md`。只有在命中对应场景时再继续加载子文件。

- `references/mybatis-xml.md`
  何时读取：设计 `Mapper XML`、`resultMap`、动态 SQL、批量 SQL、参数绑定、安全边界。
- `references/mybatis-plus.md`
  何时读取：使用 `BaseMapper`、`IService`、Wrapper、分页插件、逻辑删除、自动填充、主键策略。

建议读取顺序：

1. 先读当前 `SKILL.md`，确定是“XML 主导”还是“MP CRUD 主导”。
2. 如果问题落在复杂查询、DTO 映射、动态 SQL、批量 SQL，读取 `references/mybatis-xml.md`。
3. 如果问题落在单表 CRUD、Wrapper、分页插件、逻辑删除、自动填充，读取 `references/mybatis-plus.md`。
4. 如果是“MP 分页 + XML SQL 本体”这类混合场景，两个子文件都读，但先读 `references/mybatis-xml.md`，再读 `references/mybatis-plus.md`。

## Quick Reference

| 场景 | 首选方案 | 原因 |
| --- | --- | --- |
| 单表通用增删改查 | `BaseMapper<T>` | 少写样板代码 |
| Service 层统一 CRUD 语义 | `IService<T>` / `ServiceImpl` | 语义更稳定 |
| 条件查询/更新 | `LambdaQueryWrapper` / `LambdaUpdateWrapper` | 避免硬编码字段名 |
| 自定义列表分页 | `Page<?>` + 自定义 Mapper + XML | 兼顾分页能力和 SQL 可读性 |
| 复杂结果映射 | `resultMap` | 明确控制列到对象的映射 |
| 动态条件更新 | XML `<set>` 或 `LambdaUpdateWrapper` | 视 SQL 复杂度选择 |
| 批量参数拼接 | XML `<foreach>` | 最直接、最可控 |

## Recommended Default

团队默认采用这一条线：

- CRUD 能直接表达业务意图时，用 MP。
- SQL 一旦开始复杂，就别再把 Wrapper 当 SQL DSL 硬撑。
- 列表、报表、导出、统计类查询，优先 XML。
- 结果不是实体直出时，优先 `resultMap`，不要依赖列名碰巧对上属性名。

## One Good Example

推荐的折中写法是“MP 负责分页壳，MyBatis XML 负责 SQL 本体”。

```java
public interface UserMapper extends BaseMapper<User> {

    IPage<UserListRow> selectUserPage(Page<UserListRow> page, @Param("req") UserQuery req);
}
```

```xml
<select id="selectUserPage" resultMap="userListRowMap">
  select u.id, u.name, d.name as dept_name
  from sys_user u
  left join sys_dept d on d.id = u.dept_id
  <where>
    <if test="req.name != null and req.name != ''">
      and u.name like concat('%', #{req.name}, '%')
    </if>
    <if test="req.status != null">
      and u.status = #{req.status}
    </if>
  </where>
  order by u.id desc
</select>

<resultMap id="userListRowMap" type="com.example.user.dto.UserListRow">
  <id property="id" column="id"/>
  <result property="name" column="name"/>
  <result property="deptName" column="dept_name"/>
</resultMap>
```

这个模式适合大多数后台列表页：
- 分页对象和拦截器继续用 MP。
- SQL 可读性、join、列别名、DTO 映射继续交给 MyBatis XML。

## Red Flags

- 对外部输入直接使用 `${}`。
- 一个 Wrapper 已经长到需要解释它生成的 SQL。
- 查询结果明明是 DTO，却还在硬用 `resultType`。
- 把逻辑删除当业务状态字段复用。
- 自动填充已经依赖 `MetaObjectHandler`，却还在 `update(entity, wrapper)` 里传 `null`。

## Official References

- MyBatis: `https://mybatis.org/mybatis-3/`
- MyBatis Mapper XML: `https://mybatis.org/mybatis-3/sqlmap-xml.html`
- MyBatis Dynamic SQL: `https://mybatis.org/mybatis-3/dynamic-sql.html`
- MyBatis-Plus Introduction: `https://baomidou.com/en/introduce/`
- MyBatis-Plus Persistence Layer Interface: `https://baomidou.com/en/guides/data-interface/`
- MyBatis-Plus Wrapper: `https://baomidou.com/en/guides/wrapper/`
- MyBatis-Plus Pagination Plugin: `https://baomidou.com/en/plugins/pagination/`
