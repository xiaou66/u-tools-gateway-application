package com.ai.gateway.starter.web;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * @date 2023/11/23
 */
public class ConditionalOnWeb implements Condition {
    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        try {
             Class.forName("org.springframework.web.servlet.config.annotation.WebMvcConfigurer");
             return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
