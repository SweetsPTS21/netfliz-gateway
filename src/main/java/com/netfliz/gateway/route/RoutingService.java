package com.netfliz.gateway.route;

import com.netfliz.gateway.common.exception.GatewayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.Duration;
import java.util.Enumeration;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoutingService {

    private final RouteConfig routeConfig;

    private WebClient webClient;

    @PostConstruct
    public void init() {
        this.webClient = WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024)) // 10MB
                .build();

        log.info("Routing service initialized with {} routes", routeConfig.getRoutes().size());
        routeConfig.getRoutes().forEach(route -> log.info("  Route: {} -> {}", route.getPath(), route.getServiceUrl()));
    }

    public Optional<RouteDefinition> findRoute(String requestPath) {
        return routeConfig.getRoutes().stream()
                .filter(route -> route.matches(requestPath))
                .findFirst();
    }

    public byte[] forwardRequest(RouteDefinition route, HttpServletRequest request) {
        String baseUrl = route.getTargetUrl(request.getRequestURI());

        // Append query string if present
        final String targetUrl;
        if (request.getQueryString() != null) {
            targetUrl = baseUrl + "?" + request.getQueryString();
        } else {
            targetUrl = baseUrl;
        }

        log.debug("Forwarding {} {} -> {}", request.getMethod(), request.getRequestURI(), targetUrl);

        HttpMethod method = HttpMethod.valueOf(request.getMethod());

        WebClient.RequestBodySpec requestSpec = webClient
                .method(method)
                .uri(targetUrl);

        // Copy headers from original request
        copyHeaders(request, requestSpec);

        // Forward request body for POST, PUT, PATCH
        WebClient.RequestHeadersSpec<?> headersSpec;
        if (method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.PATCH) {
            try {
                byte[] body = request.getInputStream().readAllBytes();
                headersSpec = requestSpec.body(BodyInserters.fromValue(body));
            } catch (IOException e) {
                throw GatewayException.badRequest("Failed to read request body");
            }
        } else {
            headersSpec = requestSpec;
        }

        return headersSpec
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(body -> {
                            log.error("Downstream error: {} - {}", response.statusCode(), body);
                            return Mono.error(new GatewayException(
                                    "Downstream service error: " + body,
                                    org.springframework.http.HttpStatus.valueOf(response.statusCode().value())));
                        }))
                .bodyToMono(byte[].class)
                .timeout(Duration.ofSeconds(30))
                .onErrorResume(e -> {
                    if (e instanceof GatewayException) {
                        return Mono.error(e);
                    }
                    log.error("Error forwarding request to {}: {}", targetUrl, e.getMessage());
                    return Mono.error(GatewayException.serviceUnavailable("Downstream service unavailable"));
                })
                .block();
    }

    private void copyHeaders(HttpServletRequest request, WebClient.RequestBodySpec requestSpec) {
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();

            // Skip certain headers
            if (shouldSkipHeader(headerName)) {
                continue;
            }

            String headerValue = request.getHeader(headerName);
            requestSpec.header(headerName, headerValue);
        }

        // Add gateway-specific headers
        String userId = (String) request.getAttribute("userId");
        if (userId != null) {
            requestSpec.header("X-User-Id", userId);
        }

        requestSpec.header("X-Forwarded-By", "netfliz-gateway");
    }

    private boolean shouldSkipHeader(String headerName) {
        String lowerName = headerName.toLowerCase();
        return lowerName.equals("host")
                || lowerName.equals("content-length")
                || lowerName.equals("connection")
                || lowerName.equals("transfer-encoding");
    }
}
