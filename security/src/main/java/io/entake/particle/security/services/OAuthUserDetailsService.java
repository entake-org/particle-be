package io.entake.particle.security.services;

import io.entake.particle.security.models.OAuthUserDetails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;

public class OAuthUserDetailsService {
    private static final Logger LOGGER = LoggerFactory.getLogger(OAuthUserDetailsService.class);

    private final RestClient restClient;
    private final Environment environment;

    public OAuthUserDetailsService(RestClient restClient, Environment environment) {
        this.restClient = restClient;
        this.environment = environment;
    }

    public OAuthUserDetails getUserDetails() {
        String idToken = SecurityContextHolder.getContext().getAuthentication().getDetails().toString();

        String issuer = environment.getRequiredProperty("security.oauth2.identity_pool_url");
        Map<String, Object> configuration = restClient.get()
                .uri(issuer + "/.well-known/openid-configuration")
                .retrieve()
                .body(Map.class);

        if (configuration != null) {
            String url = configuration.get("userinfo_endpoint").toString();

            try {
                URI userInfoUri = new URI(url);
                return restClient.get()
                        .uri(userInfoUri)
                        .header(HttpHeaders.AUTHORIZATION, String.format("Bearer %s", idToken))
                        .retrieve()
                        .body(OAuthUserDetails.class);
            } catch (URISyntaxException e) {
                LOGGER.error("Error while getting user info endpoint", e);
            }
        }

        return null;
    }


}
