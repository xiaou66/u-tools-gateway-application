---
name: spring-ai-reference
description: Use when working with Spring AI and needing fast navigation to official docs for ChatClient, Advisors, VectorStore, Tool Calling, MCP, structured output, observability, or provider-specific configuration decisions
---

# Spring AI Reference

## Overview

这是一个 Spring AI 官方文档导航 skill。目标不是重复 API 手册，而是在遇到 `ChatClient`、`Advisors`、`VectorStore`、`Tool Calling`、`MCP`、`Structured Output`、`Observability`、模型提供商配置时，快速定位到正确的官方章节并避免先看博客或二手资料。

默认真相源：<https://docs.spring.io/spring-ai/reference/>

完整章节映射见 `spring-ai-reference-links.md`。需要全站页面时，不要只停留在主 skill，继续读该附属文件。

## When to Use

- 需要给 Spring Boot 项目接入 Spring AI，但不确定先看哪一页
- 知道要做 `RAG`、`Tool Calling`、`MCP`、`Structured Output`，但不知道对应的官方入口
- 需要确认 `ChatClient`、`ChatModel`、`VectorStore`、`Advisor` 的职责边界
- 需要核对可观测性、Starter、属性名、传输协议、过滤表达式等细节

不要用于：

- 非 Spring AI 框架选型
- 项目内部约定、封装层设计、业务规则
- 依赖博客总结替代官方文档

## Quick Reference

| 场景 | 官方入口 | 先看什么 |
| --- | --- | --- |
| 首次接入 Spring AI | <https://docs.spring.io/spring-ai/reference/getting-started.html> | Starter、最小示例、运行前提 |
| 概念澄清 | <https://docs.spring.io/spring-ai/reference/concepts.html> | Prompt、Embedding、Token、RAG、Tool Calling、评估 |
| 总览 API 能力 | <https://docs.spring.io/spring-ai/reference/api/index.html> | Chat、Embedding、Image、Audio、Vector Store、Tool Calling、ETL |
| 统一聊天入口 | <https://docs.spring.io/spring-ai/reference/api/chatclient.html> | `prompt()`、`call()`、`stream()`、`entity()`、默认配置、多模型 |
| 底层聊天模型抽象 | <https://docs.spring.io/spring-ai/reference/api/chatmodel.html> | `ChatModel` 能力边界、模型级选项 |
| Prompt / 模板 | <https://docs.spring.io/spring-ai/reference/api/prompt.html> | `Prompt`、`Message`、`PromptTemplate`、角色模型 |
| Advisor 链 | <https://docs.spring.io/spring-ai/reference/api/advisors.html> | `getOrder()`、请求/响应链、上下文共享 |
| RAG / 问答增强 | <https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html> | `QuestionAnswerAdvisor`、上下文拼接策略 |
| Chat Memory | <https://docs.spring.io/spring-ai/reference/api/chat-memory.html> | `MessageWindowChatMemory`、Repository 实现 |
| Embeddings | <https://docs.spring.io/spring-ai/reference/api/embeddings.html> | `EmbeddingModel`、批量嵌入、维度、metadata |
| Image | <https://docs.spring.io/spring-ai/reference/api/imageclient.html> | 图片生成入口与 provider 子页 |
| Audio | <https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html> | 转录、语音合成与 provider 子页 |
| Structured Output | <https://docs.spring.io/spring-ai/reference/api/structured-output-converter.html> | `BeanOutputConverter`、`MapOutputConverter`、原生结构化输出 |
| Tool Calling / Function Calling | <https://docs.spring.io/spring-ai/reference/api/tools.html> | `@Tool`、`@ToolParam`、`ToolCallback`、执行模式、异常处理 |
| Vector Store | <https://docs.spring.io/spring-ai/reference/api/vectordbs.html> | `VectorStoreRetriever`、`SearchRequest`、过滤 DSL、批处理 |
| ETL / 文档导入 | <https://docs.spring.io/spring-ai/reference/api/etl-pipeline.html> | Reader、Transformer、Writer、入库链路 |
| 可观测性 | <https://docs.spring.io/spring-ai/reference/observability/index.html> | `spring-boot-starter-actuator`、指标、trace、敏感字段默认关闭 |
| MCP 客户端/服务端 | <https://docs.spring.io/spring-ai/reference/api/mcp/mcp-overview.html> | Starter、传输协议、注解模型、Client/Server 角色 |
| 测试与评估 | <https://docs.spring.io/spring-ai/reference/api/testing.html> | 评估、幻觉防护、输出验证 |
| 模型提供商差异 | `spring-ai-reference-links.md` | 直接跳到 provider 分组，不要手工猜路径 |

## Full Map

如果任务包含下面任一特征，必须继续读取 `spring-ai-reference-links.md`：

- 需要找 provider 子页，而不是抽象层页面
- 需要找 `MCP` 子章节、`Vector DB` 具体实现页、`Audio/Image/Embedding` provider 页
- 需要确认某个页面是否已经存在于当前 Spring AI 参考站
- 需要做全站搜索入口，而不是只找高频主题

回退顺序：

1. 主 `SKILL.md`
2. `spring-ai-reference-links.md`
3. 官方 `sitemap.xml`

## 选型规则

- 做应用入口：先看 `ChatClient`
- 做模型适配或 provider 选项：再下钻 `ChatModel` 和具体 provider 页面
- 需要模型触发本地能力：看 `Tool Calling`，不是 `Structured Output`
- 需要把结果映射为 Java 类型：看 `Structured Output`
- 需要外部系统通过协议接入：看 `MCP`
- 需要知识库检索：看 `VectorStore` + `RAG` + `Chat Memory`
- 需要排查性能、trace、tokens、敏感数据输出：看 `Observability`

## One Example

下面这个最小示例串起 `ChatClient + RAG + Native Structured Output`，适合多数“问答并返回结构化对象”的 Spring AI 场景：

```java
record Answer(String summary, java.util.List<String> citations) {}

@Bean
ChatClient chatClient(ChatClient.Builder builder, VectorStore vectorStore) {
    return builder
            .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore).build())
            .build();
}

Answer answer = chatClient.prompt()
        .advisors(AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT)
        .user("总结订单退款规则，并给出引用点。")
        .call()
        .entity(Answer.class);
```

读这个例子时：

- `ChatClient` 用于应用侧调用编排
- `QuestionAnswerAdvisor` 负责把检索结果补进 prompt
- `AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT` 优先走模型原生结构化输出
- `entity(Answer.class)` 负责把结果映射为 Java 类型

## Common Mistakes

| 误区 | 更准确的做法 |
| --- | --- |
| 把 `Tool Calling` 当成 `Structured Output` | 前者是模型请求执行工具；后者是把模型输出映射成结构化数据 |
| 上来直接看 provider 文档 | 先看 `ChatClient`/`ChatModel` 抽象，再下钻 provider 差异 |
| RAG 只看向量库页面 | 同时看 `VectorStore`、`retrieval-augmented-generation`、`Chat Memory` |
| 忽略 `Advisor` 顺序 | `getOrder()` 决定请求和响应两侧的执行顺序 |
| 直接开启 prompt/completion 观测日志 | 先确认敏感数据暴露风险；默认值就是关闭 |
| 认为 `call()` 就已经真正执行 | 在 `ChatClient` 中，最终取 `content()` / `chatResponse()` / `entity()` 时才会触发实际读取结果 |
| 流式和阻塞式配置混用不看说明 | 先读 `ChatClient` 的 implementation notes，尤其是 reactive / servlet 依赖要求 |

## Retrieval Hints

- 搜 `ChatClient`：聊天入口、默认 system prompt、结构化返回、流式输出
- 搜 `AdvisorParams.ENABLE_NATIVE_STRUCTURED_OUTPUT`：原生结构化输出
- 搜 `QuestionAnswerAdvisor`：RAG
- 搜 `MessageWindowChatMemory`：会话记忆
- 搜 `@Tool`、`ToolCallback`、`ToolCallingManager`：工具调用
- 搜 `VectorStoreRetriever`、`SearchRequest`、`filterExpression`：向量检索
- 搜 `spring.ai.chat.client.observations`、`spring.ai.tools.observations`：可观测性配置
- 搜 `spring-ai-starter-mcp`、`@McpTool`：MCP
