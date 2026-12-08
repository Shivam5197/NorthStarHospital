package com.hospital.management.common.exception;

import com.hospital.management.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Object business(BusinessException ex, HttpServletRequest request) {
        if (isApi(request)) {
            return ResponseEntity.status(ex.getStatus()).body(ApiResponse.fail(ex.getMessage()));
        }
        return page(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(PaymentGatewayException.class)
    public Object payment(PaymentGatewayException ex, HttpServletRequest request) {
        log.warn("Payment gateway error: {}", ex.getMessage());
        if (isApi(request)) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(ApiResponse.fail(ex.getMessage()));
        }
        return page(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError field : ex.getBindingResult().getFieldErrors()) {
            errors.put(field.getField(), field.getDefaultMessage());
        }
        String message = errors.values().stream().findFirst().orElse("Invalid input");
        if (isApi(request)) {
            return ResponseEntity.badRequest().body(new ApiResponse<>(false, message, errors, java.time.Instant.now()));
        }
        return page(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Object conflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.debug("Data integrity violation", ex);
        String message = "That record conflicts with an existing one. The slot, bed, or identifier may already be taken.";
        if (isApi(request)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.fail(message));
        }
        return page(HttpStatus.CONFLICT, message);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object denied(AccessDeniedException ex, HttpServletRequest request) {
        if (isApi(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.fail("You do not have access to this resource."));
        }
        return page(HttpStatus.FORBIDDEN, "You do not have access to this page.");
    }

    @ExceptionHandler(Exception.class)
    public Object generic(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error on {}", request.getRequestURI(), ex);
        if (isApi(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.fail("Something went wrong. Please try again."));
        }
        return page(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.");
    }

    private static boolean isApi(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/api/") || uri.startsWith("/sim-gateway/");
    }

    private static ModelAndView page(HttpStatus status, String message) {
        ModelAndView mv = new ModelAndView("error/message");
        mv.addObject("message", message);
        mv.addObject("status", status.value());
        mv.setStatus(status);
        return mv;
    }
}
