package com.ai.gateway.framework.common.util.condition;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;


/**
 * 条件工具类 (不支持链式调用)<br/>
 * 实现在满足一些条件后做一些事情, 例如抛出异常.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CondUtils {

    public static void isTrueThan(Boolean condition, RuntimeException ex) {
        if (Boolean.TRUE.equals(condition)) {
            throw ex;
        }
    }

    public static void isTrueThan(Boolean condition, Exception ex) throws Exception {
        if (Boolean.TRUE.equals(condition)) {
            throw ex;
        }
    }

    public static void isFalseThan(Boolean condition, RuntimeException ex) {
        isTrueThan(!condition, ex);
    }
    public static void isFalseThan(Boolean condition, Exception ex) throws Exception {
        isTrueThan(!condition, ex);
    }

}
