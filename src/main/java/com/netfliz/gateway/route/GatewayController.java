package com.netfliz.gateway.route;

import com.netfliz.gateway.common.GatewayResponse;
import com.netfliz.gateway.common.exception.GatewayException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@Slf4j
@RestController
@RequiredArgsConstructor
public class GatewayController {

    private final RoutingService routingService;

    /**
     * Catch-all endpoint that forwards requests to downstream services
     * based on configured routes. Uses /api/v1 prefix for versioning.
     */
    @RequestMapping({ "/api/v1/**", "/graphql" })
    public ResponseEntity<byte[]> forwardRequest(HttpServletRequest request) {
        String requestPath = request.getRequestURI();
        String method = request.getMethod();

        log.debug("Received {} request to {}", method, requestPath);

        // Find matching route
        Optional<RouteDefinition> routeOpt = routingService.findRoute(requestPath);

        if (routeOpt.isEmpty()) {
            log.warn("No route found for path: {}", requestPath);
            throw GatewayException.notFound("No route configured for path: " + requestPath);
        }

        RouteDefinition route = routeOpt.get();
        log.debug("Route found: {} -> {}", route.getPath(), route.getServiceUrl());

        // Forward the request
        byte[] responseBody = routingService.forwardRequest(route, request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(responseBody);
    }

    /**
     * Health check endpoint
     */
    @RequestMapping("/health")
    public ResponseEntity<GatewayResponse<String>> health() {
        return ResponseEntity.ok(GatewayResponse.success("healthy", "Gateway is running"));
    }
}
