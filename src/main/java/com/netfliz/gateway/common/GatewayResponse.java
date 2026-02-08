package com.netfliz.gateway.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GatewayResponse<T> {
    
    private boolean success;
    private String message;
    private T data;
    private String error;
    
    @Builder.Default
    private long timestamp = Instant.now().toEpochMilli();
    
    public static <T> GatewayResponse<T> success(T data) {
        return GatewayResponse.<T>builder()
                .success(true)
                .data(data)
                .build();
    }
    
    public static <T> GatewayResponse<T> success(String message, T data) {
        return GatewayResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .build();
    }
    
    public static <T> GatewayResponse<T> error(String error) {
        return GatewayResponse.<T>builder()
                .success(false)
                .error(error)
                .build();
    }
    
    public static <T> GatewayResponse<T> error(String message, String error) {
        return GatewayResponse.<T>builder()
                .success(false)
                .message(message)
                .error(error)
                .build();
    }
}
