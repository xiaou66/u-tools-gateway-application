package com.ai.gateway.module.system.api.tag.constants;

/**
 * 标签系统常量，定义跨业务模块共享的标签用途。
 *
 * <p>用途用于区分同一资源上的不同标签字段，例如普通标签和技术栈标签需要分别替换，
 * 避免更新技术栈时误删普通标签。</p>
 */
public interface SystemTagConstants {
    /**
     * 普通标签用途，适用于分类、检索和轻量推荐。
     */
    String PURPOSE_GENERAL = "GENERAL";

    /**
     * 技术栈标签用途，适用于 Project 和 Scenario 的技术栈匹配。
     */
    String PURPOSE_TECH_STACK = "TECH_STACK";
}
