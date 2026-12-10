package com.ticketflow.apigateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TicketflowRoutes {
    @Bean
    RouteLocator publicTicketflowRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("ticketflow-customer", route -> route.path("/api/customers", "/api/customers/**", "/api/v1/me", "/api/v1/me/**")
                        .uri("lb://customer-service"))
                .route("ticketflow-booking", route -> route.path("/api/bookings/**", "/api/v1/bookings", "/api/v1/bookings/**", "/api/v1/inventory/**")
                        .uri("lb://booking-service"))
                .route("ticketflow-catalogue", route -> route.path("/api/events", "/api/events/**",
                        "/api/v1/events", "/api/v1/events/**", "/api/v1/categories", "/api/v1/categories/**",
                        "/api/v1/venues", "/api/v1/venues/**", "/api/v1/ticket-tiers/**", "/api/v1/management/events/**")
                        .uri("lb://event-service"))
                .build();
    }

    @Bean
    org.springframework.web.server.WebFilter denyInternalPaths() {
        var internal = new org.springframework.web.util.pattern.PathPatternParser();
        var direct = internal.parse("/api/v1/internal/{*rest}");
        var discovered = internal.parse("/{service}/api/v1/internal/{*rest}");
        return (exchange, chain) -> {
            var path = exchange.getRequest().getPath().pathWithinApplication();
            if (direct.matches(path) || discovered.matches(path)) {
                exchange.getResponse().setStatusCode(org.springframework.http.HttpStatus.NOT_FOUND);
                return exchange.getResponse().setComplete();
            }
            return chain.filter(exchange);
        };
    }
}
