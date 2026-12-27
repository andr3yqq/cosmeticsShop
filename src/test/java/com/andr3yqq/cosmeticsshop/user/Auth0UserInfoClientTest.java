package com.andr3yqq.cosmeticsshop.user;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.HttpServerErrorException;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class Auth0UserInfoClientTest {

    private final Auth0UserInfoClient client = new Auth0UserInfoClient();
    private HttpServer server;
    private int status = 200;
    private String authorization;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/userinfo", exchange -> {
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            byte[] body = "{\"email\":\"a@example.com\",\"email_verified\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void fetchProfile_returnsClaims() {
        assertEquals(Map.of("email", "a@example.com", "email_verified", true), client.fetchProfile(jwt()));
        assertEquals("Bearer token-value", authorization);
    }

    @Test
    void fetchProfile_tokenWithoutProfileAccess_returnsEmpty() {
        status = 403;
        assertTrue(client.fetchProfile(jwt()).isEmpty());
    }

    @Test
    void fetchProfile_serverError_isThrown() {
        status = 503;
        assertThrows(HttpServerErrorException.class, () -> client.fetchProfile(jwt()));
    }

    private Jwt jwt() {
        return Jwt.withTokenValue("token-value").header("alg", "none").subject("auth0|123")
                .issuer("http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/")
                .build();
    }
}
