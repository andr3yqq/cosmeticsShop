package com.andr3yqq.cosmeticsshop.user;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

@Component
public class Auth0UserInfoClient {

    private final RestClient restClient;

    public Auth0UserInfoClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    /**
     * @return the profile claims, or an empty map if the token has no access to a profile
     */
    public Map<String, Object> fetchProfile(Jwt jwt) {
        if (jwt.getIssuer() == null) {
            return Map.of();
        }
        String issuer = jwt.getIssuer().toString();
        String url = (issuer.endsWith("/") ? issuer : issuer + "/") + "userinfo";
        try {
            Map<String, Object> profile = restClient.get()
                    .uri(url)
                    .headers(headers -> headers.setBearerAuth(jwt.getTokenValue()))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return profile != null ? profile : Map.of();
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            return Map.of();
        }
    }
}
