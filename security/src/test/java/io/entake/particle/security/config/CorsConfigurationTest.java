package io.entake.particle.security.config;

import junit.framework.TestCase;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.lang.reflect.Field;
import java.util.List;

public class CorsConfigurationTest extends TestCase {

    public void testWildcardOriginDoesNotAllowCredentials() {
        CorsConfiguration corsConfiguration = securityCorsConfiguration(List.of("*"));

        assertFalse(corsConfiguration.getAllowCredentials());
        assertEquals("*", corsConfiguration.checkOrigin("https://client.example"));
    }

    public void testMixedWildcardAndExplicitOriginsDoNotAllowCredentials() {
        CorsConfiguration corsConfiguration = securityCorsConfiguration(List.of("https://trusted.example", "*"));

        assertFalse(corsConfiguration.getAllowCredentials());
        assertEquals("*", corsConfiguration.checkOrigin("https://unlisted.example"));
    }

    public void testExplicitOriginAllowsCredentials() {
        CorsConfiguration corsConfiguration = securityCorsConfiguration(List.of("https://trusted.example"));

        assertTrue(corsConfiguration.getAllowCredentials());
        assertEquals("https://trusted.example", corsConfiguration.checkOrigin("https://trusted.example"));
        assertNull(corsConfiguration.checkOrigin("https://unlisted.example"));
    }

    public void testMissingOriginsDisableCorsInSecurityConfiguration() {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        SecurityConfiguration securityConfiguration = new SecurityConfiguration(new StandardEnvironment(), properties);

        CorsConfiguration corsConfiguration = configurationFrom(securityConfiguration.corsConfigurationSource());

        assertFalse(corsConfiguration.getAllowCredentials());
        assertNull(corsConfiguration.checkOrigin("https://client.example"));
    }

    public void testEmptyOriginsDisableCorsInSecurityConfiguration() {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        properties.setOrigin(List.of());
        SecurityConfiguration securityConfiguration = new SecurityConfiguration(new StandardEnvironment(), properties);

        CorsConfiguration corsConfiguration = configurationFrom(securityConfiguration.corsConfigurationSource());

        assertFalse(corsConfiguration.getAllowCredentials());
        assertNull(corsConfiguration.checkOrigin("https://client.example"));
    }

    public void testMissingOriginsDisableCorsWithoutFailing() throws Exception {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        CorsSecurityConfiguration securityConfiguration = new CorsSecurityConfiguration();
        setCorsProperties(securityConfiguration, properties);

        CorsConfiguration corsConfiguration = configurationFrom(securityConfiguration.corsConfigurationSource());

        assertFalse(corsConfiguration.getAllowCredentials());
        assertNull(corsConfiguration.checkOrigin("https://client.example"));
    }

    public void testEmptyOriginsDisableCorsWithoutFailing() throws Exception {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        properties.setOrigin(List.of());
        CorsSecurityConfiguration securityConfiguration = new CorsSecurityConfiguration();
        setCorsProperties(securityConfiguration, properties);

        CorsConfiguration corsConfiguration = configurationFrom(securityConfiguration.corsConfigurationSource());

        assertFalse(corsConfiguration.getAllowCredentials());
        assertNull(corsConfiguration.checkOrigin("https://client.example"));
    }

    public void testWildcardOriginDoesNotAllowCredentialsInCorsSecurityConfiguration() throws Exception {
        CorsConfiguration corsConfiguration = legacyCorsConfiguration(List.of("*"));

        assertFalse(corsConfiguration.getAllowCredentials());
        assertEquals("*", corsConfiguration.checkOrigin("https://client.example"));
    }

    private CorsConfiguration securityCorsConfiguration(List<String> origins) {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        properties.setOrigin(origins);
        SecurityConfiguration securityConfiguration = new SecurityConfiguration(new StandardEnvironment(), properties);
        return configurationFrom(securityConfiguration.corsConfigurationSource());
    }

    private CorsConfiguration configurationFrom(CorsConfigurationSource source) {
        return ((UrlBasedCorsConfigurationSource) source).getCorsConfigurations().get("/**");
    }

    private CorsConfiguration legacyCorsConfiguration(List<String> origins) throws Exception {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        properties.setOrigin(origins);
        CorsSecurityConfiguration securityConfiguration = new CorsSecurityConfiguration();
        setCorsProperties(securityConfiguration, properties);
        return configurationFrom(securityConfiguration.corsConfigurationSource());
    }

    private void setCorsProperties(CorsSecurityConfiguration configuration,
                                   CorsConfigurationProperties properties) throws Exception {
        Field field = CorsSecurityConfiguration.class.getDeclaredField("corsConfigurationProperties");
        field.setAccessible(true);
        field.set(configuration, properties);
    }
}