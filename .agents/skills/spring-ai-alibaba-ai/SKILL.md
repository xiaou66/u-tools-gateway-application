---
name: spring-ai-alibaba-ai
description: Use when building Java AI applications with Spring AI Alibaba, including Spring Cloud Alibaba AI, Agent Framework, Graph workflows, MCP, RAG, tool calling, memory, and DashScope integration.
---

# Spring AI Alibaba AI

## Overview

Spring AI Alibaba is Alibaba Cloud's Spring ecosystem AI framework. Treat it as Spring Boot + Spring AI first: verify versions from official docs, configure providers through starters, then add Agent Framework or Graph only when orchestration is needed. For quick-start tasks, keep the first pass to a compileable `ReactAgent` or `ChatClient` demo before adding persistence, billing, RAG, or business workflows.

## When to Use

- User asks about Spring Cloud Alibaba AI, Spring AI Alibaba, `spring-ai-alibaba`, Java AI apps, DashScope, Qwen, MCP, RAG, tool calling, memory, or multi-agent workflows.
- The task involves `ReactAgent`, `SequentialAgent`, `ParallelAgent`, `LoopAgent`, `LlmRoutingAgent`, `Graph`, `StateGraph`, `Node`, edge routing, or checkpoint/resume behavior.
- A Spring Boot service needs chat, prompt templates, structured output, advisors, tool invocation, retrieval, or model configuration.

Do not use for non-Java AI stacks unless the user explicitly asks to compare them with Spring AI Alibaba.

## Official Sources

Check official docs before writing versions or APIs:

| Need | URL |
| --- | --- |
| Positioning and agents | `https://java2ai.com/docs/overview` |
| BOM and versions | `https://java2ai.com/docs/versions` |
| Quick start | `https://java2ai.com/docs/quick-start` |
| Graph workflows | `https://java2ai.com/docs/frameworks/graph-core/quick-start` |

## Quick Reference

| Area | Prefer |
| --- | --- |
| Baseline app | Spring Boot + Spring AI Alibaba starter, JDK 17+, Maven 3.8+ |
| Dependencies | Import official BOMs from `docs/versions`; avoid stale inline versions |
| Model provider | DashScope API key through env/external config, usually `AI_DASHSCOPE_API_KEY` |
| Simple chat/RAG/tool calling | `ChatClient`, advisors, tools, vector store |
| Single agent with tools | `ReactAgent` |
| Multi-agent workflow | `SequentialAgent`, `ParallelAgent`, `LoopAgent`, `LlmRoutingAgent` |
| Complex workflow | Graph runtime with explicit state, nodes, and edges |

## Quick Start Checklist

Use this when the user points to `java2ai.com/docs/quick-start`, asks for a Spring AI Alibaba demo, or needs a minimal agent service.

1. Confirm JDK 17+ and Maven 3.8+.
2. Verify current Spring Boot, Spring AI, and Spring AI Alibaba versions from `https://java2ai.com/docs/versions` before editing a `pom.xml`.
3. Prefer existing project dependency management. If adding quick-start dependencies, use official artifacts such as `spring-ai-alibaba-agent-framework` and `spring-ai-alibaba-starter-dashscope`.
4. Put DashScope credentials in env or external config. Do not commit real keys.
5. Start with one narrow agent entry point, then add structured output or hooks only if the user needs them.

The quick-start page may show inline versions in examples. Treat those as examples, not the source of truth, because version alignment belongs to `docs/versions`.

## 项目命令规则

本仓库已经包含 Maven Wrapper。执行 Maven 命令时，必须在仓库根目录通过 `./mvnw` 运行。

禁止在本项目使用全局 `mvn`，包括 `mvn test`、`mvn -pl ...`、`mvn dependency:*`、`mvn spring-boot:*` 等命令。遇到这些命令时，必须改成等价的 `./mvnw ...`。

示例：

```bash
./mvnw -pl cloud-ai/cloud-ai-service -am test
./mvnw -pl cloud-application -am test -DskipTests
./mvnw dependency:tree
```

## Implementation Rules

1. Confirm exact BOM/dependency versions from `docs/versions` before editing `pom.xml`.
2. Keep credentials in env, external Spring config, or secret management.
3. Start narrow: `ChatClient` before agent; Agent Framework before custom Graph.
4. Wrap prompts, tools, retrievers, and agent entry points behind Spring beans.
5. Validate model/tool output before databases, shell commands, HTTP clients, or business workflows.

## Minimal Pattern

```java
@RestController
class ChatController {
    private final ChatClient chatClient;

    ChatController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @GetMapping("/chat")
    String chat(@RequestParam String input) {
        return chatClient.prompt()
                .user(input)
                .call()
                .content();
    }
}
```

Before using this pattern, verify the current starter and properties in the quick start.

## Agent Quick Start Pattern

For a first `ReactAgent`, wire `ChatClient`, `ToolCallbackProvider`, and `MemorySaver` through Spring beans so tests can replace each dependency independently.

```java
@Configuration
class AiAgentConfiguration {
    @Bean
    ReactAgent assistantAgent(ChatClient chatClient, ToolCallbackProvider tools) {
        return ReactAgent.builder()
                .name("assistant")
                .description("面向单轮问答与工具调用的最小代理")
                .chatClient(chatClient)
                .toolCallbackProvider(tools)
                .checkpointSaver(new MemorySaver())
                .build();
    }
}
```

Use `outputType` and `outputSchema` only when downstream code needs a stable structured contract. For exploratory chat, plain text is cheaper and easier to debug.

Use `hooks` for observable lifecycle behavior such as trace logging, metrics, guardrails, or validation. Do not put business writes in hooks unless retries and idempotency are already designed.

## Common Mistakes

| Mistake | Fix |
| --- | --- |
| Copying old milestone dependency versions | Re-check `docs/versions` and keep Boot/Spring AI/Spring AI Alibaba aligned |
| Copying quick-start inline versions blindly | Treat quick-start versions as examples; use `docs/versions` as the version source |
| Building a Graph for a single prompt | Use `ChatClient` or a simple agent first |
| Hardcoding DashScope API keys | Use env or externalized config |
| Treating model output as trusted | Parse, validate, and fail closed |
| Giant orchestration service | Split prompt, tool, retrieval, and orchestration responsibilities |
| Putting side effects inside hooks too early | Keep hooks observable unless idempotency, retry, and failure semantics are explicit |

## Verification

- In this project, use Maven Wrapper (`./mvnw`), not global `mvn`.
- For dependency changes, run Maven Wrapper tests with a 60-second timeout where practical.
- For examples, compile against the project dependency set.
- For agent/graph workflows, test normal path, tool failure, empty output, invalid structured output, and retry/timeout behavior.
