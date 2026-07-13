package com.ai.gateway.starter.web.handler;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.CommonResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Objects;

/**
 * Web 全局异常处理器，负责把框架异常、参数异常和业务异常统一转换为 CommonResult。
 *
 * <p>该处理器属于 starter 基础能力，业务模块不应重复定义同类兜底逻辑，避免响应结构不一致。</p>
 */
@RestControllerAdvice
@AllArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private static final String PARAMETER_ERROR = "请求参数缺失:%s";

    /**
     * 处理所有异常，主要是提供给 Filter 使用
     * 因为 Filter 不走 SpringMVC 的流程，但是我们又需要兜底处理异常，所以这里提供一个全量的异常处理过程，保持逻辑统一。
     *
     * @param request 请求
     * @param ex 异常
     * @return 通用返回
     */
    public CommonResult<Object> allExceptionHandler(HttpServletRequest request, HttpServletResponse response, Throwable ex) {

        if (ex instanceof NotLoginException e) {
            return handleLoginException(e, response);
        }

        if (ex instanceof NotPermissionException e) {
            return handleNotPermissionException(e, response);
        }

        if (ex instanceof NotRoleException e) {
            return handleNotRoleException(e, response);
        }

        if (ex instanceof MissingServletRequestParameterException e) {
            return missingServletRequestParameterExceptionHandler(e);
        }
        if (ex instanceof MethodArgumentTypeMismatchException e) {
            return methodArgumentTypeMismatchExceptionHandler(e);
        }
        if (ex instanceof MethodArgumentNotValidException e) {
            return methodArgumentNotValidExceptionExceptionHandler(e);
        }
        if (ex instanceof IllegalArgumentException e) {
            return handleIllegalArgumentException(e);
        }

        if (ex instanceof BindException e) {
            return bindExceptionHandler(e);
        }
        if (ex instanceof ConstraintViolationException e) {
            return constraintViolationExceptionHandler(e);
        }

        if (ex instanceof NoHandlerFoundException e) {
            return noHandlerFoundExceptionHandler(e);
        }
        if (ex instanceof HttpRequestMethodNotSupportedException e) {
            return httpRequestMethodNotSupportedExceptionHandler(e);
        }
        if (ex instanceof ServiceException e) {
            return serviceExceptionHandler(e);
        }

        return defaultExceptionHandler(request, ex);
    }

    /**
     * 处理系统异常，兜底处理所有的一切
     */
    @ExceptionHandler(value = Exception.class)
    public CommonResult<Object> defaultExceptionHandler(HttpServletRequest req, Throwable ex) {
        // 情况一：处理表不存在的异常

        // 情况二：部分特殊的库的处理
        if (Objects.equals("io.github.resilience4j.ratelimiter.RequestNotPermitted", ex.getClass().getName())) {
            return requestNotPermittedExceptionHandler(req, ex);
        }

        // 情况三：处理异常
        log.error("[defaultExceptionHandler]", ex);
        // 当前 starter 只负责记录日志并返回统一错误；持久化异常日志应由后续业务审计模块接入。
        return CommonResult.error(GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR.getCode(), GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR.getMsg());
    }

    /**
     * 处理 Resilience4j 限流抛出的异常
     */
    public CommonResult<Object> requestNotPermittedExceptionHandler(HttpServletRequest req, Throwable ex) {
        log.warn("[requestNotPermittedExceptionHandler][url({}) 访问过于频繁]", req.getRequestURL(), ex);
        return CommonResult.error(GlobalErrorCodeConstants.REPEATED_REQUESTS);
    }

    /**
     * 处理 SpringMVC 请求参数缺失
     * 例如说，接口上设置了 @RequestParam("xx") 参数，结果并未传递 xx 参数
     */
    @ExceptionHandler(value = MissingServletRequestParameterException.class)
    public CommonResult<Object> missingServletRequestParameterExceptionHandler(MissingServletRequestParameterException ex) {
        log.warn("[missingServletRequestParameterExceptionHandler]", ex);
        return CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), String.format(PARAMETER_ERROR, ex.getParameterName()));
    }


    /**
     * 处理 SpringMVC 请求参数类型错误
     * 例如说，接口上设置了 @RequestParam("xx") 参数为 Integer，结果传递 xx 参数类型为 String
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public CommonResult<Object> methodArgumentTypeMismatchExceptionHandler(MethodArgumentTypeMismatchException ex) {
        log.warn("[missingServletRequestParameterExceptionHandler]", ex);
        return CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), String.format(PARAMETER_ERROR, ex.getMessage()));
    }

    /**
     * 处理 SpringMVC 参数校验不正确
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public CommonResult<Object> methodArgumentNotValidExceptionExceptionHandler(MethodArgumentNotValidException ex) {
        log.warn("[methodArgumentNotValidExceptionExceptionHandler]:{}", ex.getMessage());
        FieldError fieldError = ex.getBindingResult().getFieldError();
        assert fieldError != null; // 断言，避免告警
        return CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), String.format(PARAMETER_ERROR, fieldError.getDefaultMessage()));
    }

    /**
     * 处理 SpringMVC 参数绑定不正确，本质上也是通过 Validator 校验
     */
    @ExceptionHandler(BindException.class)
    public CommonResult<Object> bindExceptionHandler(BindException ex) {
        log.warn("[handleBindException]: {}", ex.getMessage());
        FieldError fieldError = ex.getFieldError();
        assert fieldError != null; // 断言，避免告警
        return CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), String.format(PARAMETER_ERROR, fieldError.getDefaultMessage()));
    }

    /**
     * 处理 Validator 校验不通过产生的异常
     */
    @ExceptionHandler(value = ConstraintViolationException.class)
    public CommonResult<Object> constraintViolationExceptionHandler(ConstraintViolationException ex) {
        log.warn("[constraintViolationExceptionHandler]", ex);
        ConstraintViolation<?> constraintViolation = ex.getConstraintViolations().iterator().next();
        return CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), String.format(PARAMETER_ERROR, constraintViolation.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public CommonResult<Object> handleIllegalArgumentException(IllegalArgumentException e) {
        log.warn("[handleIllegalArgumentException] : {}", e.getMessage());
        e.printStackTrace();
        return CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), e.getMessage());
    }

    /**
     * 处理 SpringMVC 请求地址不存在 <br/>
     *
     * 注意，它需要设置如下两个配置项：<br/>
     * 1. spring.mvc.throw-exception-if-no-handler-found 为 true <br/>
     * 2. spring.mvc.static-path-pattern 为 /statics/**
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public CommonResult<Object> noHandlerFoundExceptionHandler(NoHandlerFoundException ex) {
        log.warn("[noHandlerFoundExceptionHandler]", ex);
        return CommonResult.error(GlobalErrorCodeConstants.NOT_FOUND.getCode(), String.format("请求地址不存在:%s", ex.getRequestURL()));
    }

    /**
     * 处理 SpringMVC 请求方法不正确
     * 例如说，A 接口的方法为 GET 方式，结果请求方法为 POST 方式，导致不匹配
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public CommonResult<Object> httpRequestMethodNotSupportedExceptionHandler(HttpRequestMethodNotSupportedException ex) {
        log.warn("[httpRequestMethodNotSupportedExceptionHandler]", ex);
        return CommonResult.error(GlobalErrorCodeConstants.METHOD_NOT_ALLOWED.getCode(), String.format("请求方法不正确:%s", ex.getMessage()));
    }

    /**
     * 处理业务异常 ServiceException
     * 例如说，商品库存不足，用户手机号已存在。
     */
    @ExceptionHandler(value = ServiceException.class)
    public CommonResult<Object> serviceExceptionHandler(ServiceException ex) {
        log.info("[serviceExceptionHandler]", ex);
        return CommonResult.error(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(NotLoginException.class)
    @ResponseBody
    public CommonResult<Object> handleLoginException(Exception e, HttpServletResponse response) {
        return CommonResult.error(GlobalErrorCodeConstants.UNAUTHORIZED);
    }

    @ExceptionHandler(NotPermissionException.class)
    @ResponseBody
    public CommonResult<Object> handleNotPermissionException(Exception e, HttpServletResponse response) {
        return CommonResult.error(GlobalErrorCodeConstants.FORBIDDEN);
    }

    /** 角色校验失败与权限校验失败使用相同的业务禁止访问语义。 */
    @ExceptionHandler(NotRoleException.class)
    @ResponseBody
    public CommonResult<Object> handleNotRoleException(Exception e, HttpServletResponse response) {
        return CommonResult.error(GlobalErrorCodeConstants.FORBIDDEN);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public CommonResult<Object> handleNoResourceFoundException(NoResourceFoundException e) {
        log.warn("[handleNoResourceFoundException] : {}", e.getMessage());
        return CommonResult.error(GlobalErrorCodeConstants.NOT_FOUND);
    }

}
