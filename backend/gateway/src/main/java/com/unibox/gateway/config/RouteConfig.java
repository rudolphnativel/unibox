package com.unibox.gateway.config;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.removeRequestHeader;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.setPath;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * Routes are declared in Java so that the compiler checks them. Services are resolved by name
 * through Spring Cloud LoadBalancer (see ADR-0003).
 */
@Configuration(proxyBeanMethods = false)
public class RouteConfig {

    static final String AUTH_SERVICE = "auth-service";
    static final String MAIL_SERVICE = "mail-service";

    @Bean
    RouterFunction<ServerResponse> authRoutes() {
        return route(AUTH_SERVICE)
                .route(path("/api/v1/auth/**"), http())
                .filter(lb(AUTH_SERVICE))
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> mailRoutes() {
        // The mail service authenticates with the access token only: cookies never reach it.
        return route(MAIL_SERVICE)
                .route(
                        path(
                                "/api/v1/mail-accounts/**",
                                "/api/v1/mail-providers/**",
                                "/api/v1/messages/**"),
                        http())
                .before(removeRequestHeader(HttpHeaders.COOKIE))
                .filter(lb(MAIL_SERVICE))
                .build();
    }

    /** Relays each service's OpenAPI contract so that the frontend client can be generated. */
    @Bean
    @ConditionalOnBooleanProperty("unibox.gateway.expose-api-docs")
    RouterFunction<ServerResponse> apiDocsRoutes() {
        return route("api-docs-auth")
                .route(path("/v3/api-docs/auth"), http())
                .before(setPath("/v3/api-docs"))
                .filter(lb(AUTH_SERVICE))
                .build()
                .and(
                        route("api-docs-mail")
                                .route(path("/v3/api-docs/mail"), http())
                                .before(setPath("/v3/api-docs"))
                                .filter(lb(MAIL_SERVICE))
                                .build());
    }
}
