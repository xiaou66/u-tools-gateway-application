package com.ai.gateway.module.ai.task.convert;

import com.ai.gateway.module.ai.task.controller.app.vo.AppPrepareTaskContextReqVO;
import com.ai.gateway.module.ai.task.controller.app.vo.AppPreparedTaskContextRespVO;
import com.ai.gateway.module.ai.task.dto.PrepareTaskCommand;
import com.ai.gateway.module.ai.task.dto.PreparedTaskContext;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 任务上下文转换器，保持 App 层 VO 与服务层 DTO 的边界清晰。
 */
@Mapper
public interface AiTaskPreparationConvert {
    /**
     * 转换器单例。
     */
    AiTaskPreparationConvert INSTANCE = Mappers.getMapper(AiTaskPreparationConvert.class);

    /**
     * App 请求转换为服务命令。
     *
     * @param req App 请求
     * @return 服务命令
     */
    PrepareTaskCommand toCommand(AppPrepareTaskContextReqVO req);

    /**
     * 服务结果转换为 App 响应。
     *
     * @param context 服务结果
     * @return App 响应
     */
    AppPreparedTaskContextRespVO toRespVO(PreparedTaskContext context);
}
