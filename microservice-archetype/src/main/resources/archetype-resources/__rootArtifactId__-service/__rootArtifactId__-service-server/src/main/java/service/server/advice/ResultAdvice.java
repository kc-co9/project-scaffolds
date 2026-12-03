package ${package}.service.server.advice;

import com.fasterxml.jackson.databind.JsonNode;
import ${package}.common.ApiResponse;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.AbstractJackson2HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** Wrap JSON application results without changing raw or framework protocols. */
@RestControllerAdvice(basePackages = "${package}")
public class ResultAdvice implements ResponseBodyAdvice<Object> {
    @Override
    public boolean supports(
            MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        Class<?> type = returnType.getParameterType();
        return AbstractJackson2HttpMessageConverter.class.isAssignableFrom(converterType)
                && !ResponseEntity.class.isAssignableFrom(type)
                && type != void.class
                && type != Void.class;
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType contentType,
            Class<? extends HttpMessageConverter<?>> converterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body == null
                || body instanceof ApiResponse<?>
                || body instanceof String
                || body instanceof byte[]
                || body instanceof Resource
                || body instanceof StreamingResponseBody
                || body instanceof ProblemDetail
                || body instanceof JsonNode
                || response.getHeaders().getContentDisposition().isAttachment()
                || !MediaType.APPLICATION_JSON.isCompatibleWith(contentType)) {
            return body;
        }
        return ApiResponse.success(body);
    }
}
