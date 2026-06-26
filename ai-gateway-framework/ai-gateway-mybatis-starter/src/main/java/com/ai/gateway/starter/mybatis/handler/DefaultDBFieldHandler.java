package com.ai.gateway.starter.mybatis.handler;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.ai.gateway.starter.mybatis.dataobject.BaseActionUserDO;
import com.ai.gateway.starter.mybatis.dataobject.BaseDO;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;
import java.util.Objects;

public class DefaultDBFieldHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        if (Objects.nonNull(metaObject)
                && metaObject.getOriginalObject() instanceof BaseDO baseDO) {
            LocalDateTime current = LocalDateTime.now();
            if (baseDO.getCreateTime() == null) {
                baseDO.setCreateTime(current);
            }

            if (baseDO.getUpdateTime() == null) {
                baseDO.setUpdateTime(current);
            }


            if (baseDO instanceof BaseActionUserDO baseActionUserPO) {
                Long userId = null;
                try {
                    userId = StpUtil.getLoginIdAsLong();
                } catch (Exception ignore) {}

                // 当前登录用户不为空，创建人为空，则当前登录用户为创建人
                if (Objects.nonNull(userId) && Objects.isNull(baseActionUserPO.getCreator())) {
                    baseActionUserPO.setCreator(userId);
                } else {
                    baseActionUserPO.setCreator(0L);
                }

                // 当前登录用户不为空，更新人为空，则当前登录用户为更新人
                if (Objects.nonNull(userId) && Objects.isNull(baseActionUserPO.getUpdater())) {
                    baseActionUserPO.setUpdater(userId);
                } else {
                    baseActionUserPO.setUpdater(0L);
                }
            }
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        Object modifyTime = getFieldValByName("updateTime", metaObject);
        if (Objects.isNull(modifyTime)) {
            setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        }

        if (metaObject.getOriginalObject() instanceof BaseActionUserDO) {
            // 当前登录用户不为空，更新人为空，则当前登录用户为更新人
            Object modifier = getFieldValByName("updater", metaObject);
            Long userId = null;
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception ignore) {}
            if (Objects.nonNull(userId) && Objects.isNull(modifier)) {
                setFieldValByName("updater", userId, metaObject);
            }
        }
    }
}
