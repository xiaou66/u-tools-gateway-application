package com.ai.gateway.framework.common.exception;


import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class ServiceExceptionHelper {
    public static ServiceException exception(ErrorCode errorCode) {
        return new ServiceException(errorCode);
    }
    public static ServiceException exception(Integer code, String message) {
        return new ServiceException(code, message);
    }

    public static ServiceException exception(ErrorCode errorCode, String message) {
        return new ServiceException(errorCode)
                .setMessage(message);
    }
}
