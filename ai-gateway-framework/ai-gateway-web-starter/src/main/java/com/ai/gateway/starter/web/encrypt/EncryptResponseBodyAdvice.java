package com.ai.gateway.starter.web.encrypt;

import com.ai.gateway.framework.common.exception.ServiceException;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.CommonResult;
import com.ai.gateway.framework.common.util.json.JsonUtils;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import javax.crypto.SecretKey;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;

@RestControllerAdvice
public class EncryptResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private static final String CLIENT_PUBLIC_KEY_HEADER = "x-key";
    private static final int CLIENT_PUBLIC_KEY_MAX_LENGTH = 4096;

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return returnType.hasMethodAnnotation(EncryptResponse.class);
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (!(body instanceof CommonResult<?> commonResult)) {
            return body;
        }
        if (!CommonResult.isSuccess(commonResult.code())) {
            return body;
        }
        Object data = commonResult.data();
        if (data == null || data instanceof EncryptedData) {
            return body;
        }

        String publicKeyBase64 = validateClientPublicKeyHeader(request.getHeaders().getFirst(CLIENT_PUBLIC_KEY_HEADER));
        try {
            String dataJson = JsonUtils.toJsonString(data);
            SecretKey aesKey = CryptoUtils.generateAesKey();
            String encryptedData = CryptoUtils.aesGcmEncrypt(dataJson, aesKey);
            PublicKey publicKey = CryptoUtils.parseRsaPublicKey(publicKeyBase64);
            String encryptedKey = CryptoUtils.rsaEncryptByPublicKey(aesKey.getEncoded(), publicKey);
            return new CommonResult<>(commonResult.code(), new EncryptedData(encryptedData, encryptedKey), commonResult.msg());
        } catch (IllegalArgumentException ex) {
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST);
        } catch (GeneralSecurityException ex) {
            throw new ServiceException(GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR);
        } catch (Exception ex) {
            throw new ServiceException(GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR);
        }
    }

    private String validateClientPublicKeyHeader(String clientPublicKeyHeader) {
        if (!StringUtils.hasText(clientPublicKeyHeader)) {
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        String trimmedKey = URLDecoder.decode(clientPublicKeyHeader.trim(), StandardCharsets.UTF_8);
        if (trimmedKey.length() > CLIENT_PUBLIC_KEY_MAX_LENGTH) {
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST);
        }
        return trimmedKey;
    }
}
