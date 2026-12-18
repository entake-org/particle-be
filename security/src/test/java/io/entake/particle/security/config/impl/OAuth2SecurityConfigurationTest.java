package io.entake.particle.security.config.impl;

import com.nimbusds.jose.proc.SimpleSecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import io.entake.particle.security.config.CorsConfigurationProperties;
import io.entake.particle.security.filter.AutoLoginFilter;
import io.entake.particle.security.filter.impl.OAuth2AutoLoginFilter;
import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.authentication.AuthenticationManager;

import java.util.Date;
import java.util.Map;

import static org.mockito.Mockito.mock;

public class OAuth2SecurityConfigurationTest extends TestCase {

    public void testCreatesJwtProcessorWithoutFetchingJwkSetImmediately() throws Exception {
        OAuth2SecurityConfiguration configuration = configuration(
                "https://identity.example.com/pool", "/.well-known/jwks.json");

        ConfigurableJWTProcessor<SimpleSecurityContext> processor = configuration.configurableJWTProcessor();

        assertNotNull(processor);
    }

    public void testClaimsVerifierAcceptsAccessTokenWithoutAudience() throws Exception {
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = configuration(
                "https://identity.example.com/pool", "/.well-known/jwks.json").configurableJWTProcessor();
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .issuer("https://identity.example.com/pool")
                .subject("alice")
                .expirationTime(new Date(System.currentTimeMillis() + 60_000))
                .claim("token_use", "access")
                .claim("client_id", "client")
                .build();

        processor.getJWTClaimsSetVerifier().verify(claimsSet, null);
    }

    public void testCreatesFilterUsingProcessorAndAuthenticationManager() throws Exception {
        OAuth2SecurityConfiguration configuration = configuration(
                "https://identity.example.com/pool", "/.well-known/jwks.json");
        AuthenticationManager manager = mock(AuthenticationManager.class);
        ConfigurableJWTProcessor<SimpleSecurityContext> processor = configuration.configurableJWTProcessor();

        AutoLoginFilter filter = configuration.autoLoginFilter(manager, processor);

        assertTrue(filter instanceof OAuth2AutoLoginFilter);
    }

    public void testRejectsMalformedJwkSetUrl() {
        OAuth2SecurityConfiguration configuration = configuration("not a url", "");
        try {
            configuration.configurableJWTProcessor();
            fail("Expected malformed JWK URL to be rejected");
        } catch (java.net.MalformedURLException expected) {
            assertNotNull(expected);
        }
    }

    private OAuth2SecurityConfiguration configuration(String issuer, String suffix) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "security.oauth2.timeout.connection", 1000,
                "security.oauth2.timeout.read", 1000,
                "security.oauth2.identity_pool_url", issuer,
                "security.oauth2.jwks_suffix", suffix,
                "security.oauth2.client_id", "client")));
        return new OAuth2SecurityConfiguration(environment, new CorsConfigurationProperties());
    }
}