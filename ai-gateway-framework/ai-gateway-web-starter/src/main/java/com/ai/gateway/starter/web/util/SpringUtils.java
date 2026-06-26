package com.ai.gateway.starter.web.util;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
public class SpringUtils implements ApplicationContextAware {

    @Value("${spring.profiles.active}")
    private String active;

    private static ApplicationContext APPLICATION_CONTEXT;

    public ApplicationContext getApplication() {
        return APPLICATION_CONTEXT;
    }

    public static <T> T getBean(Class<T> clazz) {
        return APPLICATION_CONTEXT.getBean(clazz);
    }

    public static ApplicationContext getContext() {
        return APPLICATION_CONTEXT;
    }




    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        APPLICATION_CONTEXT = applicationContext;
    }

    public boolean isProd() {
        return "prod".equals(active);
    }
}
