package com.netfliz.gateway.route;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "gateway")
public class RouteConfig {

    private List<RouteDefinition> routes = new ArrayList<>();
}
