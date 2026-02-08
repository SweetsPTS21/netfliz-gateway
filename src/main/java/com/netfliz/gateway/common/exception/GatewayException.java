package com.netfliz.gateway.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class GatewayException extends RuntimeException {
    
    private final HttpStatus status;
    private final String errorCode;
    
    public GatewayException(String message) {
        super(message);
        this.status = HttpStatus.INTERNAL_SERVER_ERROR;
        this.errorCode = "GATEWAY_ERROR";
    }
    
    public GatewayException(String message, HttpStatus status) {
        super(message);
        this.status = status;
        this.errorCode = "GATEWAY_ERROR";
    }
    
    public GatewayException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
    
    public static GatewayException unauthorized(String message) {
        return new GatewayException(message, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
    }
    
    public static GatewayException forbidden(String message) {
        return new GatewayException(message, HttpStatus.FORBIDDEN, "FORBIDDEN");
    }
    
    public static GatewayException badRequest(String message) {
        return new GatewayException(message, HttpStatus.BAD_REQUEST, "BAD_REQUEST");
    }
    
    public static GatewayException notFound(String message) {
        return new GatewayException(message, HttpStatus.NOT_FOUND, "NOT_FOUND");
    }
    
    public static GatewayException tooManyRequests(String message) {
        return new GatewayException(message, HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED");
    }
    
    public static GatewayException serviceUnavailable(String message) {
        return new GatewayException(message, HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE");
    }
}
