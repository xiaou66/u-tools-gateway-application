package com.ai.gateway.framework.common.util.number;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * @date 2025/1/19
 */
public class ValueConvertUtils {
    public static BigDecimal fen2Yuan(Long fenValue) {
        if (Objects.isNull(fenValue)) {
            return null;
        }
        return new BigDecimal(fenValue).divide(BigDecimal.valueOf(100), 2, RoundingMode.FLOOR);
    }
}
