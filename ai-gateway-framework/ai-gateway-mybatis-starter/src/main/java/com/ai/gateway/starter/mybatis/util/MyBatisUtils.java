package com.ai.gateway.starter.mybatis.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ai.gateway.framework.common.pojo.PageParam;

/**
 * Mybatis 一些工具方法 <br/>
 *
 */
public final class MyBatisUtils {


    /**
     * 返回分页参数
     * @param pageParam 分页参数
     * @return Page<T>
     * @param <T>
     */
    public static <T> Page<T> buildPage(PageParam pageParam) {
       return new Page<>(pageParam.getPageNo(), pageParam.getPageSize());
    }


}
