package com.netfliz.gateway.route;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RouteDefinition {

    private String id;
    private String path;
    private String serviceUrl;
    private boolean stripPrefix;
    private boolean requiresAuth;
    private List<String> methods;
    private Integer rateLimit;

    /**
     * Check if this route matches the given request path
     */
    public boolean matches(String requestPath) {
        if (path == null || requestPath == null) {
            return false;
        }

        // Handle wildcard pattern /fw/main/**
        if (path.endsWith("/**")) {
            String prefix = path.substring(0, path.length() - 3);
            return requestPath.startsWith(prefix);
        }

        // Handle single wildcard /fw/main/*
        if (path.endsWith("/*")) {
            String prefix = path.substring(0, path.length() - 2);
            if (!requestPath.startsWith(prefix)) {
                return false;
            }
            String remaining = requestPath.substring(prefix.length());
            return !remaining.contains("/") || remaining.equals("/");
        }

        // Exact match
        return path.equals(requestPath);
    }

    /**
     * Get the target URL by stripping prefix if configured
     */
    public String getTargetUrl(String requestPath) {
        if (!stripPrefix || path == null) {
            return serviceUrl + requestPath;
        }

        // Strip the prefix pattern
        String prefix = path;
        if (prefix.endsWith("/**")) {
            prefix = prefix.substring(0, prefix.length() - 3);
        } else if (prefix.endsWith("/*")) {
            prefix = prefix.substring(0, prefix.length() - 2);
        }

        String strippedPath = requestPath.substring(prefix.length());
        if (!strippedPath.startsWith("/")) {
            strippedPath = "/" + strippedPath;
        }

        return serviceUrl + strippedPath;
    }
}
