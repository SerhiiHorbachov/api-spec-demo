package com.tokenkeepers.analytics;

import com.tokenkeepers.analytics.api.model.ErrorResponseDto;   // GENERATED from common.yaml
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Makes every error body match the ErrorResponse schema from the contract.
 * (Spring's default error body has a different shape, which would break the contract.)
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** required / minLength / minimum violated -> 400 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponseDto> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    /** Same rules, when they are checked by method-level validation (@Validated on the generated interface) */
    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ErrorResponseDto> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    /** Broken JSON, unknown enum value, invalid date-time -> 400 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponseDto> handleUnreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Request body is not valid JSON or contains an invalid value (check enums and date-time format)");
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorResponseDto> handleApi(ApiException ex) {
        return error(ex.getStatus(), ex.getCode(), ex.getMessage());
    }

    /** Anything else */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponseDto> handleOther(Exception ex) {
        // Spring's own web errors (404, 405, 415 ...) keep their status code
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            return error(status, "HTTP_" + status.value(), ex.getMessage());
        }
        log.error("Unexpected error", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected error");
    }

    private static ResponseEntity<ErrorResponseDto> error(HttpStatusCode status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponseDto().code(code).message(message));
    }
}
