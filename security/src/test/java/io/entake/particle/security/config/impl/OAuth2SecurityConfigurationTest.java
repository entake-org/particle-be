package io.entake.particle.security.config.impl;

import com.nimbusds.jose.proc.SimpleSecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.BadJWTException;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.JWTClaimsSetVerifier;
import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.util.Date;
import java.util.Map;

public class OAuth2SecurityConfigurationTest extends TestCase {

    private static final String ISSUER = "https://identity.example.com/pool";
    private static final String CLIENT_ID = "expected-client";

    public void testProcessorRequiresExpectedIssuerAudienceExpirationAndSubject() throws Exception {
        JWTClaimsSetVerifier<SimpleSecurityContext> verifier = claimsVerifier();

        verifier.verify(validClaims(), null);
        assertRejected(verifier, claimsWithout("exp"));
        assertRejected(verifier, claimsWithout("sub"));
        assertRejected(verifier, claimsWithIssuer("https://another-issuer.example.com"));
        assertRejected(verifier, claimsWithAudience("another-client"));
    }

    public void testProcessorRejectsExpiredAndNotYetValidClaims() throws Exception {
        JWTClaimsSetVerifier<SimpleSecurityContext> verifier = claimsVerifier();
        Date now = new Date();

        JWTClaimsSet expiredClaims = new JWTClaimsSet.Builder(validClaims())
                .expirationTime(new Date(now.getTime() - 120_000L))
                .build();
        JWTClaimsSet notYetValidClaims = new JWTClaimsSet.Builder(validClaims())
                .notBeforeTime(new Date(now.getTime() + 120_000L))
                .build();

        assertRejected(verifier, expiredClaims);
        assertRejected(verifier, notYetValidClaims);
    }

    private JWTClaimsSetVerifier<SimpleSecurityContext> claimsVerifier() throws Exception {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("oauth-test", Map.of(
                "security.oauth2.timeout.connection", 1000,
                "security.oauth2.timeout.read", 1000,
                "security.oauth2.identity_pool_url", ISSUER,
                "security.oauth2.jwks_suffix", "/.well-known/jwks.json",
                "security.oauth2.client_id", CLIENT_ID
        )));

        ConfigurableJWTProcessor<SimpleSecurityContext> processor =
                new OAuth2SecurityConfiguration(environment, null).configurableJWTProcessor();
        JWTClaimsSetVerifier<SimpleSecurityContext> verifier = processor.getJWTClaimsSetVerifier();
        assertNotNull("JWT claims verifier must be configured", verifier);
        return verifier;
    }

    private JWTClaimsSet validClaims() {
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(CLIENT_ID)
                .subject("user-123")
                .expirationTime(new Date(System.currentTimeMillis() + 120_000L))
                .build();
    }

    private JWTClaimsSet claimsWithout(String claim) throws Exception {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(CLIENT_ID);
        if (!"sub".equals(claim)) {
            claims.subject("user-123");
        }
        if (!"exp".equals(claim)) {
            claims.expirationTime(new Date(System.currentTimeMillis() + 120_000L));
        }
        return claims.build();
    }

    private JWTClaimsSet claimsWithIssuer(String issuer) throws Exception {
        return new JWTClaimsSet.Builder(validClaims()).issuer(issuer).build();
    }

    private JWTClaimsSet claimsWithAudience(String audience) throws Exception {
        return new JWTClaimsSet.Builder(validClaims()).audience(audience).build();
    }

    private void assertRejected(JWTClaimsSetVerifier<SimpleSecurityContext> verifier, JWTClaimsSet claimsSet) {
        try {
            verifier.verify(claimsSet, null);
            fail("Expected invalid JWT claims to be rejected");
        } catch (BadJWTException expected) {
            // Expected.
        }
    }
}