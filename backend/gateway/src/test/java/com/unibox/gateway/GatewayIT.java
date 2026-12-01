package com.unibox.gateway;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/** Runs the gateway against a fake downstream service and a real Redis. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class GatewayIT {

    private static final String ORIGIN = "https://app.unibox.test";

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> redis =
            new GenericContainer<>("redis:8-alpine").withExposedPorts(6379);

    private static final RSAKey signingKey = generateKey();
    private static final HttpServer downstream = startDownstream();

    @Autowired private MockMvc mockMvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String base = "http://localhost:" + downstream.getAddress().getPort();
        registry.add(
                "spring.cloud.discovery.client.simple.instances.auth-service[0].uri", () -> base);
        registry.add(
                "spring.cloud.discovery.client.simple.instances.mail-service[0].uri", () -> base);
        registry.add("unibox.gateway.jwk-set-uri", () -> base + "/.well-known/jwks.json");
        registry.add("unibox.gateway.allowed-origin", () -> ORIGIN);
        registry.add("unibox.gateway.rate-limit.sensitive-per-window", () -> "3");
    }

    @AfterAll
    static void stopDownstream() {
        downstream.stop(0);
    }

    @Test
    void proxiesPublicAuthEndpointsAndTagsTheRequest() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                                .with(from("10.0.0.1")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("auth-ok")))
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    void requiresTheCsrfTokenToUseTheRefreshCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh").with(from("10.0.0.7")))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .with(from("10.0.0.7"))
                                .cookie(new Cookie("XSRF-TOKEN", "same-value"))
                                .header("X-XSRF-TOKEN", "same-value"))
                .andExpect(status().isOk());
    }

    @Test
    void requiresAValidTokenForProtectedRoutes() throws Exception {
        mockMvc.perform(get("/api/v1/messages").with(from("10.0.0.2")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void forwardsAuthenticatedRequestsWithoutCookies() throws Exception {
        mockMvc.perform(
                        get("/api/v1/messages")
                                .with(from("10.0.0.3"))
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("unibox"))
                                .header(HttpHeaders.COOKIE, "unibox_refresh=secret"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("secret"))))
                .andExpect(content().string(containsString("request-id=")))
                .andExpect(content().string(not(containsString("request-id=null"))));
    }

    @Test
    void rejectsATokenIssuedForAnotherAudience() throws Exception {
        mockMvc.perform(
                        get("/api/v1/messages")
                                .with(from("10.0.0.4"))
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("other-app")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsTheFrontendOriginOnly() throws Exception {
        mockMvc.perform(
                        options("/api/v1/auth/login")
                                .header(HttpHeaders.ORIGIN, ORIGIN)
                                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN));

        mockMvc.perform(
                        options("/api/v1/auth/login")
                                .header(HttpHeaders.ORIGIN, "https://evil.example")
                                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void limitsLoginAttemptsPerClient() throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            mockMvc.perform(
                            post("/api/v1/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{}")
                                    .with(from("10.0.0.5")))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                                .with(from("10.0.0.5")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));
    }

    @Test
    void addsSecurityHeadersAndDeniesUnknownPaths() throws Exception {
        mockMvc.perform(get("/internal/anything").with(from("10.0.0.6")))
                .andExpect(status().is4xxClientError())
                .andExpect(
                        header().string(
                                        "Content-Security-Policy",
                                        containsString("default-src 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    private static RequestPostProcessor from(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    private static String token(String audience) {
        Instant now = Instant.now();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .issuer("unibox-auth")
                        .audience(List.of(audience))
                        .subject("7f0c3a52-1f0e-4a4e-9b8f-2a6f8d3f9c11")
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(300))
                        .build();
        JwsHeader header =
                JwsHeader.with(SignatureAlgorithm.RS256).keyId(signingKey.getKeyID()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(signingKey)))
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }

    private static RSAKey generateKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test-1").generate();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static HttpServer startDownstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext(
                    "/.well-known/jwks.json",
                    exchange -> reply(exchange, new JWKSet(signingKey.toPublicJWK()).toString()));
            server.createContext("/api/v1/auth", exchange -> reply(exchange, "{\"auth-ok\":true}"));
            server.createContext(
                    "/api/v1/messages",
                    exchange -> {
                        String cookie = exchange.getRequestHeaders().getFirst("Cookie");
                        String requestId = exchange.getRequestHeaders().getFirst("X-Request-Id");
                        reply(exchange, "cookie=" + cookie + " request-id=" + requestId);
                    });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void reply(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
