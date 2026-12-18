package io.entake.particle.security.config;

import junit.framework.TestCase;

import java.util.List;

public class CorsConfigurationPropertiesTest extends TestCase {

    public void testPropertyAccessors() {
        CorsConfigurationProperties properties = new CorsConfigurationProperties();
        properties.setOrigin(List.of("https://client.example"));
        properties.setMethods(List.of("GET", "POST"));
        properties.setMaxage(3600L);
        properties.setAllowheaders(List.of("Authorization"));
        properties.setExposeheaders(List.of("X-Request-Id"));

        assertEquals(List.of("https://client.example"), properties.getOrigin());
        assertEquals(List.of("GET", "POST"), properties.getMethods());
        assertEquals(Long.valueOf(3600), properties.getMaxage());
        assertEquals(List.of("Authorization"), properties.getAllowheaders());
        assertEquals(List.of("X-Request-Id"), properties.getExposeheaders());
    }
}