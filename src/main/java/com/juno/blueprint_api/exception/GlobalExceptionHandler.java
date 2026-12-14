package com.juno.blueprint_api.exception;

import com.juno.blueprint_api.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.TreeMap;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AnalysisNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleAnalysisNotFound(
            HttpServletRequest request, AnalysisNotFoundException ex) {
        return lookupError(request, HttpStatus.NOT_FOUND, ex.getReason());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            HttpServletRequest request, MethodArgumentTypeMismatchException ex) {
        String message = "Invalid value for '" + ex.getName() + "'";
        return lookupError(request, HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(HttpServletRequest request) {
        return lookupError(request, HttpStatus.BAD_REQUEST, "Request body must contain valid JSON");
    }

    private ResponseEntity<ApiErrorResponse> lookupError(
            HttpServletRequest request, HttpStatus status, String message) {
        var response = new ApiErrorResponse(
                LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI());
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationError(
            HttpServletRequest request,
            MethodArgumentNotValidException ex
    ) {

        var bindingResult = ex.getBindingResult();
        var firstError = bindingResult.getFieldError();
        String errorMessage = firstError == null ? "Invalid request" : firstError.getDefaultMessage();
        var fieldErrors = bindingResult.getFieldErrors().stream()
                .collect(Collectors.groupingBy(
                        FieldError::getField,
                        TreeMap::new,
                        Collectors.mapping(DefaultMessageSourceResolvable::getDefaultMessage, Collectors.toList())));

        ApiErrorResponse apiErrorResponse = new ApiErrorResponse(
                LocalDateTime.now(),
                ex.getStatusCode().value(),
                "Validation Error",
                errorMessage,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity.badRequest().body(apiErrorResponse);
    }

}
