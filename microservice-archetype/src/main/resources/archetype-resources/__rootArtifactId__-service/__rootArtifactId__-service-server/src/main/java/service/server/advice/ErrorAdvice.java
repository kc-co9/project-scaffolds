package ${package}.service.server.advice;

import java.util.Arrays;
import ${package}.common.ApiResponse;
import ${package}.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ErrorAdvice extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorAdvice.class);

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception error,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        // Keep framework status and protocol headers, never exception contents.
        String code =
                switch (status.value()) {
                    case 400 -> "INVALID_REQUEST";
                    case 404 -> "NOT_FOUND";
                    case 405 -> "METHOD_NOT_ALLOWED";
                    case 406 -> "NOT_ACCEPTABLE";
                    case 413 -> "PAYLOAD_TOO_LARGE";
                    case 415 -> "UNSUPPORTED_MEDIA_TYPE";
                    default -> status.is5xxServerError() ? "INTERNAL_ERROR" : "REQUEST_REJECTED";
                };
        String message =
                switch (status.value()) {
                    case 400 -> "Invalid request";
                    case 404 -> "Resource not found";
                    case 405 -> "Method not allowed";
                    case 406 -> "Response type not acceptable";
                    case 413 -> "Payload too large";
                    case 415 -> "Unsupported media type";
                    default ->
                            status.is5xxServerError()
                                    ? "Internal server error"
                                    : "Request rejected";
                };
        if (status.is5xxServerError()) {
            logFailure(error);
        }
        return super.handleExceptionInternal(
                error, ApiResponse.failure(code, message), headers, status, request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> invalidArgument(Exception error) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.failure("INVALID_REQUEST", "Invalid request"));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> rejected(BusinessException error) {
        return ResponseEntity.status(409)
                .body(ApiResponse.failure(error.getCode(), error.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> unexpected(Exception error) {
        logFailure(error);
        return ResponseEntity.status(500)
                .body(ApiResponse.failure("INTERNAL_ERROR", "Internal server error"));
    }

    private void logFailure(Exception error) {
        // Messages and causes may contain credentials; retain bounded stack locations only.
        LOG.error(
                "Unhandled request failure type={} stack={}",
                error.getClass().getName(),
                Arrays.toString(
                        Arrays.copyOf(
                                error.getStackTrace(),
                                Math.min(error.getStackTrace().length, 24))));
    }
}
