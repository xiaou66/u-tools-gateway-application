package com.ai.gateway.framework.common.pojo;


import com.ai.gateway.framework.common.util.json.JsonUtils;

/**
 * 实现这个接口类将拥有 toJson 方法 <br/>
 * 将当前类格式化字符串的功能
 */
public interface JsonAble {
    default String toJson() {
        return JsonUtils.toJsonString(this);
    }
}
