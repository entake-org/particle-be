package io.entake.particle.security.filter.impl;

import com.nimbusds.jwt.JWTClaimsSet;
import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Map;

public class OAuth2AutoLoginFilterTest extends TestCase {
    private static final String ISSUER = "https://identity.example.com/pool";
    private static final String CLIENT_ID = "expected-client";

    public void testAcceptsTokenForConfiguredClient() {
        assertTrue(filter().checkClientId(claimsWithAudience(CLIENT_ID)));
    }

    public void testRejectsTokenForDifferentClient() {
        assertFalse(filter().checkClientId(claimsWithAudience("another-client")));
    }

    public void testRejectsTokenWithoutAudience() {
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder().issuer(ISSUER).build();

        assertFalse(filter().checkClientId(claimsSet));
    }

    private OAuth2AutoLoginFilter filter() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "security.oauth2.identity_pool_url", ISSUER,
                "security.oauth2.client_id", CLIENT_ID
        )));
        return new OAuth2AutoLoginFilter(null, null, environment);
    }

    private JWTClaimsSet claimsWithAudience(String audience) {
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(audience)
                .build();
    }
}