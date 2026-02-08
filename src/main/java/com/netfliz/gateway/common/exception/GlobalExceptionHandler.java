package com.netfliz.gateway.common.exception;

import com.netfliz.gateway.common.GatewayResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(GatewayException.class)
    public ResponseEntity<GatewayResponse<Void>> handleGatewayException(GatewayException ex) {
        log.error("Gateway exception: {} - {}", ex.getErrorCode(), ex.getMessage());
        
        GatewayResponse<Void> response = GatewayResponse.<Void>builder()
                .success(false)
                .message(ex.getMessage())
                .error(ex.getErrorCode())
                .build();
        
        return ResponseEntity.status(ex.getStatus()).body(response);
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<GatewayResponse<Void>> handleGenericException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        
        GatewayResponse<Void> response = GatewayResponse.<Void>builder()
                .success(false)
                .message("An unexpected error occurred")
                .error("INTERNAL_ERROR")
                .build();
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
