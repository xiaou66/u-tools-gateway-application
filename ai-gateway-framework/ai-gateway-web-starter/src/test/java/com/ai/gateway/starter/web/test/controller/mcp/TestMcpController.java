/*
 * 业务定位：验证 MCP 路由不会被管理端全局登录门禁误匹配。
 */
package com.ai.gateway.starter.web.test.controller.mcp;

import com.ai.gateway.framework.common.pojo.CommonResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 非管理端 MCP 测试 Controller。 */
@RestController
@RequestMapping("/mcp")
public class TestMcpController {
    /** 返回不经过管理端身份门禁的协议测试结果。 */
    @GetMapping
    public CommonResult<Boolean> invoke() {
        return CommonResult.success(true);
    }
}
