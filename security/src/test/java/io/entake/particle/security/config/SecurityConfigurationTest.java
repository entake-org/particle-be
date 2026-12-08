package io.entake.particle.security.config;

import junit.framework.TestCase;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SecurityConfigurationTest extends TestCase {

    public void testUsesConfiguredPublicAndAuthenticatedUrlPatterns() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                SecurityConfiguration.PUBLIC_URLS_PROPERTY, "/public/**,/health",
                SecurityConfiguration.AUTHENTICATED_URLS_PROPERTY, "/api/private/**,/admin/**")));
        TestConfiguration configuration = new TestConfiguration(environment);

        assertEquals("/public/**", configuration.publicPatterns()[0]);
        assertEquals("/health", configuration.publicPatterns()[1]);
        assertEquals("/api/private/**", configuration.authenticatedPatterns()[0]);
        assertEquals("/admin/**", configuration.authenticatedPatterns()[1]);
        assertEquals("/api/**", configuration.apiPath());
    }

    public void testUsesDefaultUrlPatternsWhenPropertiesAreAbsent() {
        TestConfiguration configuration = new TestConfiguration(new StandardEnvironment());

        assertEquals("/api/public/**", configuration.publicPatterns()[0]);
        assertEquals("/api/**", configuration.authenticatedPatterns()[0]);
    }

    public void testAuthenticationProviderLoadsUserDetailsByName() {
        TestConfiguration configuration = new TestConfiguration(new StandardEnvironment());
        AuthenticationProvider provider = configuration.authenticationProvider();

        Authentication result = provider.authenticate(new PreAuthenticatedAuthenticationToken("alice", "token"));

        assertTrue(result.isAuthenticated());
        assertEquals("alice", ((UserDetails) result.getPrincipal()).getUsername());
    }

    public void testAuthenticationManagerDelegatesToSpringConfiguration() {
        TestConfiguration configuration = new TestConfiguration(new StandardEnvironment());
        AuthenticationConfiguration springConfiguration = mock(AuthenticationConfiguration.class);
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        when(springConfiguration.getAuthenticationManager()).thenReturn(authenticationManager);

        assertSame(authenticationManager, configuration.authenticationManager(springConfiguration));
    }

    private static class TestConfiguration extends SecurityConfiguration {
        private TestConfiguration(StandardEnvironment environment) {
            super(environment, new CorsConfigurationProperties());
        }

        private String[] publicPatterns() {
            return getPublicUrlPatterns();
        }

        private String[] authenticatedPatterns() {
            return getAuthenticatedUrlPatterns();
        }

        private String apiPath() {
            return getApiPath();
        }
    }
}