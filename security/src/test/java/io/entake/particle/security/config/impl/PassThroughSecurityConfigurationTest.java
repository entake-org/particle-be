package io.entake.particle.security.config.impl;

import io.entake.particle.security.config.CorsConfigurationProperties;
import io.entake.particle.security.filter.AutoLoginFilter;
import io.entake.particle.security.filter.impl.PassThroughSecurityFilter;
import junit.framework.TestCase;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.security.authentication.AuthenticationManager;

import static org.mockito.Mockito.mock;

public class PassThroughSecurityConfigurationTest extends TestCase {

    public void testCreatesPassThroughFilterUsingAuthenticationManager() {
        AuthenticationManager manager = mock(AuthenticationManager.class);
        PassThroughSecurityConfiguration configuration = new PassThroughSecurityConfiguration(
                new StandardEnvironment(), new CorsConfigurationProperties());

        AutoLoginFilter filter = configuration.autoLoginFilter(manager);

        assertTrue(filter instanceof PassThroughSecurityFilter);
    }
}