package com.ai.gateway.framework.common.util.number;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.ThreadLocalRandom;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class RandomNumberUtils {

    public static ThreadLocalRandom getRandom() {
        return ThreadLocalRandom.current();
    }


    /**
     * 生成随机数
     * @param min 最小值
     * @param max 最大值
     * @param includeMin 是否包含最小值
     * @param includeMax 是否包含最大值
     * @return 随机数
     */
    public static int randomInt(int min, int max, boolean includeMin, boolean includeMax) {
        if (!includeMin) {
            ++min;
        }

        if (includeMax) {
            --max;
        }

        return getRandom().nextInt(min, max);
    }
    /**
     * 生成随机数 [minInclude,maxExclude) 范围的随机数<br/>
     * 如果有其他生成需求可以调用 {@link RandomNumberUtils#randomInt(int, int, boolean, boolean)} 方法
     *
     * @param minInclude 最小值
     * @param maxExclude 最大值(不包含)
     * @return
     */
    public static int randomInt(int minInclude, int maxExclude) {
        return randomInt(minInclude, maxExclude, true, false);
    }

    /**
     * 生成随机数
     * @param min 最小值
     * @param max 最大值
     * @param includeMin 是否包含最小值
     * @param includeMax 是否包含最大值
     * @return 随机数
     */
    public static long randomLong(long min, long max, boolean includeMin, boolean includeMax) {
        if (!includeMin) {
            ++min;
        }

        if (includeMax) {
            --max;
        }

        return getRandom().nextLong(min, max);
    }

    /**
     * 生成随机数 [minInclude,maxExclude) 范围的随机数<br/>
     * 如果有其他生成需求可以调用 {@link RandomNumberUtils#randomLong(long, long, boolean, boolean)} 方法
     *
     * @param minInclude 最小值
     * @param maxExclude 最大值(不包含)
     * @return
     */
    public static long randomLong(long minInclude, long maxExclude) {
        return randomLong(minInclude, maxExclude, true, false);
    }


}
